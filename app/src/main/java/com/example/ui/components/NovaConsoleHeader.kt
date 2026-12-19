package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.performance.LocalNovaPerf
import com.example.performance.NovaPerfMode
import com.example.ui.theme.NovaCyan
import kotlin.math.roundToInt

enum class ConsoleCategory(val labelRu: String) {
  ALL("Все"),
  SYSTEM("Система"),
  STICKERS("Стикеры"),
  UPDATES("Обновления"),
  DIAGNOSTICS("Диагностика"),
  MODERATION("Модерация"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsoleOverviewHeader(
  isNetworkAvailable: Boolean,
  isPasswordVerified: Boolean,
  perfMode: NovaPerfMode,
  hasUpdateAvailable: Boolean,
  minimalMode: Boolean,
  selectedCategory: ConsoleCategory,
  onSelectCategory: (ConsoleCategory) -> Unit,
  glassBlurIntensityDp: Float = 18f,
  onSetGlassBlurIntensityDp: (Float) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  val effectiveBlurDp = perf.effectiveBlurDp(glassBlurIntensityDp)

  val categories = if (minimalMode) {
    listOf(
      ConsoleCategory.ALL,
      ConsoleCategory.SYSTEM,
      ConsoleCategory.STICKERS,
      ConsoleCategory.UPDATES,
      ConsoleCategory.DIAGNOSTICS,
    )
  } else {
    ConsoleCategory.entries
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    NovaGlassCard(
      cornerRadius = 20.dp,
      highlighted = hasUpdateAvailable,
      accentBorderColor = if (hasUpdateAvailable) NovaCyan else MaterialTheme.colorScheme.primary,
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (minimalMode) "Центр управления" else "Сводка состояния",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NovaGlassStatusPill(
            text = if (isNetworkAvailable) "Сеть онлайн" else "Оффлайн",
            accentColor = if (isNetworkAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            icon = if (isNetworkAvailable) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
          )
          NovaGlassStatusPill(
            text = if (isPasswordVerified) "Доступ открыт" else "Обычный доступ",
            accentColor = if (isPasswordVerified) NovaCyan else MaterialTheme.colorScheme.secondary,
            icon = if (isPasswordVerified) Icons.Filled.LockOpen else Icons.Filled.Lock,
          )
          NovaGlassStatusPill(
            text = "CPU: ${perfMode.labelRu}",
            accentColor = MaterialTheme.colorScheme.tertiary,
            icon = Icons.Filled.Memory,
          )
          if (hasUpdateAvailable) {
            NovaGlassStatusPill(
              text = "Есть обновление",
              accentColor = NovaCyan,
              icon = Icons.Filled.SystemUpdate,
            )
          }
        }

        HorizontalDivider(
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )

        // Glassmorphism backdrop blur intensity slider
        Column(
          verticalArrangement = Arrangement.spacedBy(2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.BlurOn,
                contentDescription = null,
                tint = if (perf.isEcoMode) MaterialTheme.colorScheme.onSurfaceVariant else NovaCyan,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Размытие стекла (Glassmorphism)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = if (perf.isEcoMode) {
                "Выкл (Эко)"
              } else {
                "${effectiveBlurDp.roundToInt()} px"
              },
              style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
              color = if (perf.isEcoMode) MaterialTheme.colorScheme.onSurfaceVariant else NovaCyan,
              modifier = Modifier.testTag("console_glass_blur_value"),
            )
          }

          Slider(
            value = glassBlurIntensityDp.coerceIn(0f, 32f),
            onValueChange = { onSetGlassBlurIntensityDp(it.coerceIn(0f, 32f)) },
            valueRange = 0f..32f,
            enabled = !perf.isEcoMode,
            colors = SliderDefaults.colors(
              thumbColor = NovaCyan,
              activeTrackColor = NovaCyan,
              inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("console_glass_blur_slider"),
          )

          if (perf.isEcoMode) {
            Text(
              text = "Отключено в режиме «Эко» для плавной работы на слабых телефонах.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("console_category_chips"),
    ) {
      items(categories) { category ->
        val selected = selectedCategory == category
        FilterChip(
          selected = selected,
          onClick = { onSelectCategory(category) },
          label = {
            Text(
              text = category.labelRu,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
          },
          colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (perf.isEcoMode) 0.96f else 0.65f),
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
          border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.48f),
          ),
          modifier = Modifier.testTag("console_category_${category.name}"),
        )
      }
    }
  }
}
