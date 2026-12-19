package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NovaSettingsState
import com.example.data.remote.NovaNotifications
import com.example.ui.theme.NovaCyan

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationCalibrationSheet(
  settings: NovaSettingsState,
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onSetMessageSoundsEnabled: (Boolean) -> Unit,
  onSetVibrateEnabled: (Boolean) -> Unit,
  onSetHideNotificationPreview: (Boolean) -> Unit,
  onSetDndEnabled: (Boolean) -> Unit,
  onSetQuietHoursEnabled: (Boolean) -> Unit,
  onSetQuietHoursRange: (Int, Int) -> Unit,
  onSetNotificationCooldownSec: (Int) -> Unit,
  onTestSound: () -> Unit,
  onTestPush: (Boolean) -> Unit,
  onClearAllNotifications: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var refreshTick by remember { mutableIntStateOf(0) }
  val health = remember(refreshTick, settings) {
    NovaNotifications.inspectNotificationHealth(context)
  }
  val permLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    refreshTick += 1
    if (granted) {
      onSetNotificationsEnabled(true)
    }
  }

  val statusCardColor by animateColorAsState(
    targetValue = when {
      !health.systemNotificationsEnabled || health.messageChannelMutedByOs || !settings.notificationsEnabled ->
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
      health.dndOrQuietActive -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
      else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    },
    animationSpec = tween(220),
    label = "notif_health_card_color",
  )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("notification_calibration_sheet"),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val maxH = (maxHeight * 0.90f).coerceAtLeast(320.dp).coerceAtMost(760.dp)
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .heightIn(max = maxH)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.Tune,
              contentDescription = null,
              tint = NovaCyan,
              modifier = Modifier.size(24.dp),
            )
            Column {
              Text(
                text = "Калибровка уведомлений",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Каналы Android, тихие часы и антиспам сигнала",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("notif_calibration_close"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Закрыть")
          }
        }

        Surface(
          color = statusCardColor,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = when {
                !health.systemNotificationsEnabled || health.messageChannelMutedByOs || !settings.notificationsEnabled ->
                  Icons.Filled.Warning
                health.dndOrQuietActive -> Icons.Filled.Bedtime
                else -> Icons.Filled.CheckCircle
              },
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = when {
                  !health.hasRuntimePermission -> "Нет системного разрешения на уведомления"
                  !health.systemNotificationsEnabled -> "Уведомления отключены в настройках Android"
                  health.messageChannelMutedByOs -> "Основной канал сообщений заглушён в ОС"
                  !settings.notificationsEnabled -> "Уведомления в Notechat выключены"
                  settings.dndEnabled -> "Режим «Не беспокоить» активен вручную"
                  health.quietHoursActiveNow -> "Сейчас идут тихие часы (${settings.quietHoursRangeLabelRu()})"
                  else -> "Все каналы откалиброваны и активны"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Антиспам звука: ${if (settings.notificationCooldownSec == 0) "выкл" else "${settings.notificationCooldownSec} сек"} • Показ текста: ${if (settings.hideNotificationPreview) "скрыт" else "открыт"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (!health.hasRuntimePermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          FilledTonalButton(
            onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("calibration_grant_perm_button"),
          ) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Выдать разрешение на уведомления")
          }
        }

        // Core toggles card
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CalibrationToggleRow(
              icon = if (settings.notificationsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
              title = "Уведомления о сообщениях",
              subtitle = "Фоновые push и сгруппированные диалоги",
              checked = settings.notificationsEnabled,
              onCheckedChange = onSetNotificationsEnabled,
              tag = "calib_notif_enabled",
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            CalibrationToggleRow(
              icon = Icons.Filled.VolumeUp,
              title = "Звук сообщений",
              subtitle = "Единый сигнал без наложения каналов",
              checked = settings.messageSoundsEnabled,
              onCheckedChange = onSetMessageSoundsEnabled,
              tag = "calib_sound_enabled",
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            CalibrationToggleRow(
              icon = Icons.Filled.NotificationsActive,
              title = "Вибрация",
              subtitle = "Тактильный отклик в шторке и фоне",
              checked = settings.vibrateEnabled,
              onCheckedChange = onSetVibrateEnabled,
              tag = "calib_vibrate_enabled",
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            CalibrationToggleRow(
              icon = Icons.Filled.VisibilityOff,
              title = "Скрывать текст на экране блокировки",
              subtitle = "В уведомлении отображается только «Новое сообщение»",
              checked = settings.hideNotificationPreview,
              onCheckedChange = onSetHideNotificationPreview,
              tag = "calib_hide_preview",
            )
          }
        }

        // Focus / DND / Quiet Hours card
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CalibrationToggleRow(
              icon = Icons.Filled.Bedtime,
              title = "Не беспокоить (DND)",
              subtitle = "Временно заглушить все входящие пуши и звонки",
              checked = settings.dndEnabled,
              onCheckedChange = onSetDndEnabled,
              tag = "calib_dnd_switch",
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            CalibrationToggleRow(
              icon = Icons.Filled.Bedtime,
              title = "Тихие часы по расписанию",
              subtitle = "Автоматический DND: ${settings.quietHoursRangeLabelRu()}",
              checked = settings.quietHoursEnabled,
              onCheckedChange = onSetQuietHoursEnabled,
              tag = "calib_quiet_hours_switch",
            )

            AnimatedVisibility(visible = settings.quietHoursEnabled) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = "Быстрые интервалы сна",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  val presets = listOf(
                    Triple(22 * 60, 7 * 60, "22:00 – 07:00"),
                    Triple(23 * 60, 8 * 60, "23:00 – 08:00"),
                    Triple(0, 9 * 60, "00:00 – 09:00"),
                    Triple(21 * 60, 6 * 60, "21:00 – 06:00"),
                  )
                  presets.forEach { (startMin, endMin, label) ->
                    val selected = settings.quietHoursStartMinute == startMin && settings.quietHoursEndMinute == endMin
                    FilterChip(
                      selected = selected,
                      onClick = { onSetQuietHoursRange(startMin, endMin) },
                      label = { Text(label) },
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      onSetQuietHoursRange(settings.quietHoursStartMinute - 30, settings.quietHoursEndMinute)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text("Начало -30м", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  OutlinedButton(
                    onClick = {
                      onSetQuietHoursRange(settings.quietHoursStartMinute + 30, settings.quietHoursEndMinute)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Text("Начало +30м", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }

        // Anti-spam sound cooldown calibration
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Антиспам-пауза звука в одном чате",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Если собеседник отправляет серию сообщений подряд, повторный звук приглушается",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val cooldownOptions = listOf(0 to "0с", 3 to "3с", 10 to "10с", 30 to "30с")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              cooldownOptions.forEachIndexed { idx, (sec, label) ->
                SegmentedButton(
                  selected = settings.notificationCooldownSec == sec,
                  onClick = { onSetNotificationCooldownSec(sec) },
                  shape = SegmentedButtonDefaults.itemShape(idx, cooldownOptions.size),
                  modifier = Modifier.testTag("calib_cooldown_$sec"),
                ) {
                  Text(label)
                }
              }
            }
          }
        }

        // Live calibration test buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = { onTestPush(false) },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("calib_test_push_button"),
          ) {
            Text("Тест Push", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = { onTestPush(true) },
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("calib_test_silent_push_button"),
          ) {
            Text("Тихий тест", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onTestSound,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("calib_test_sound_button"),
          ) {
            Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Звук", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = onClearAllNotifications,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("calib_clear_notifications_button"),
          ) {
            Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Очистить", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        OutlinedButton(
          onClick = {
            val intent = Intent().apply {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
              } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = Uri.fromParts("package", context.packageName, null)
              }
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("calib_open_android_settings"),
        ) {
          Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Каналы и права в системе Android")
        }

        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun CalibrationToggleRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (checked) NovaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag),
    )
  }
}
