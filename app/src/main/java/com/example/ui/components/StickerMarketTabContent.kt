package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.CustomStickerPack
import com.example.data.model.PublicStickerPack
import com.example.data.model.UiState
import com.example.ui.theme.NovaCyan

private enum class MarketFilterMode(val labelRu: String) {
  ALL("Все"),
  LOTTIE("Lottie"),
  ANIMATED("Анимация"),
  POPULAR("Популярные"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerMarketTabContent(
  marketPacksState: UiState<List<PublicStickerPack>>,
  currentUserId: String,
  customStickerPacks: List<CustomStickerPack>,
  installedPackIds: Set<String>,
  isPublishing: Boolean,
  onDownloadPack: (PublicStickerPack) -> Unit,
  onToggleLikePack: (PublicStickerPack) -> Unit,
  onPublishPack: (pack: CustomStickerPack, description: String, tags: List<String>) -> Unit,
  onDeletePack: (PublicStickerPack) -> Unit,
  onRefresh: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val liquidGlass = LocalNovaLiquidGlassEnabled.current
  val isDark = isNovaDarkSurface()

  var searchQuery by remember { mutableStateOf("") }
  var isSearchOpen by remember { mutableStateOf(false) }
  var filterMode by remember { mutableStateOf(MarketFilterMode.ALL) }
  var selectedTag by remember { mutableStateOf<String?>(null) }
  var showPublishDialog by remember { mutableStateOf(false) }

  val allMarketPacks = (marketPacksState as? UiState.Success)?.data.orEmpty()
  val installedIds = remember(customStickerPacks, installedPackIds) {
    customStickerPacks.map { it.id }.toSet() + installedPackIds
  }
  val allTags = remember(allMarketPacks) {
    allMarketPacks.flatMap { it.tags }
      .map { it.trim().lowercase() }
      .filter { it.isNotBlank() }
      .distinct()
      .sorted()
  }

  val filteredPacks = remember(allMarketPacks, searchQuery, filterMode, selectedTag) {
    val q = searchQuery.trim().lowercase().removePrefix("#")
    val base = allMarketPacks.filter { pack ->
      val modeMatch = when (filterMode) {
        MarketFilterMode.ALL -> true
        MarketFilterMode.LOTTIE -> pack.hasLottie
        MarketFilterMode.ANIMATED -> pack.hasAnimated || pack.hasLottie
        MarketFilterMode.POPULAR -> true
      }
      val tagMatch = selectedTag == null || pack.tags.any { it.equals(selectedTag, ignoreCase = true) }
      val qMatch = q.isBlank() ||
        pack.title.lowercase().contains(q) ||
        pack.description.lowercase().contains(q) ||
        pack.authorName.lowercase().contains(q) ||
        pack.authorNovaId.lowercase().contains(q) ||
        pack.category.lowercase().contains(q) ||
        pack.tags.any { it.lowercase().contains(q) } ||
        (q == "lottie" && pack.hasLottie)
      modeMatch && tagMatch && qMatch
    }
    if (filterMode == MarketFilterMode.POPULAR) {
      base.sortedByDescending { it.downloadCount * 2 + it.likedBy.size }
    } else {
      base
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticker_market_tab_content"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilledTonalButton(
        onClick = { showPublishDialog = true },
        enabled = !isPublishing && customStickerPacks.isNotEmpty(),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("sticker_market_publish_button"),
      ) {
        if (isPublishing) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Опубликовать свой пак", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      IconButton(
        onClick = {
          isSearchOpen = !isSearchOpen
          if (!isSearchOpen) searchQuery = ""
        },
        modifier = Modifier.testTag("sticker_market_search_toggle"),
      ) {
        Icon(
          imageVector = if (isSearchOpen) Icons.Filled.Close else Icons.Filled.Search,
          contentDescription = if (isSearchOpen) "Закрыть поиск по Маркету" else "Поиск по Маркету стикеров",
          tint = if (isSearchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    AnimatedVisibility(
      visible = isSearchOpen || searchQuery.isNotEmpty(),
      enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(tween(220)),
      exit = shrinkVertically(tween(170)) + fadeOut(tween(140)),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Поиск по названию, автору, #тегу или lottie...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sticker_market_search_input"),
      )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(MarketFilterMode.entries) { mode ->
        FilterChip(
          selected = filterMode == mode,
          onClick = { filterMode = mode },
          label = { Text(mode.labelRu) },
          modifier = Modifier.testTag("market_filter_${mode.name}"),
        )
      }
    }

    if (allTags.isNotEmpty()) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.testTag("market_tag_filter_row"),
      ) {
        item(key = "market_tag_all") {
          FilterChip(
            selected = selectedTag == null,
            onClick = { selectedTag = null },
            label = { Text("Все теги") },
          )
        }
        items(allTags, key = { "mtag_$it" }) { tag ->
          val active = selectedTag.equals(tag, ignoreCase = true)
          FilterChip(
            selected = active,
            onClick = { selectedTag = if (active) null else tag },
            label = { Text("#$tag") },
            modifier = Modifier.testTag("market_tag_filter_$tag"),
          )
        }
      }
    }

    when (marketPacksState) {
      is UiState.Loading -> {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = NovaCyan)
        }
      }

      is UiState.Error -> {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = marketPacksState.message.ifBlank { "Не удалось загрузить Маркет стикеров" },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            OutlinedButton(onClick = onRefresh) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Повторить")
            }
          }
        }
      }

      is UiState.Success -> {
        if (filteredPacks.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (liquidGlass) 0.36f else 0.9f),
            shape = RoundedCornerShape(18.dp),
            border = if (liquidGlass) rememberLiquidGlassBorder(width = 0.65.dp) else null,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sticker_market_empty_state"),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Storefront,
                contentDescription = null,
                tint = NovaCyan,
                modifier = Modifier.size(34.dp),
              )
              Text(
                text = if (allMarketPacks.isEmpty()) {
                  "Маркет пока пуст — опубликуйте первый набор!"
                } else {
                  "По вашему запросу наборы не найдены"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Пользователи Notechat могут публиковать сюда свои стикерпаки, включая Lottie-анимации.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 340.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(filteredPacks, key = { "mkt_${it.id}" }) { pack ->
              val localId = "market_${pack.id.take(40)}"
              val isInstalled = localId in installedIds
              val isMine = pack.authorUid == currentUserId && currentUserId.isNotBlank()
              val isLiked = currentUserId.isNotBlank() && currentUserId in pack.likedBy
              val previewItems = remember(pack.id, pack.packJson) {
                pack.decodeCustomPack()?.stickers?.take(5).orEmpty()
              }

              Surface(
                color = if (liquidGlass) {
                  MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.34f else 0.56f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(18.dp),
                border = if (liquidGlass) {
                  rememberLiquidGlassBorder(
                    accentColor = if (pack.hasLottie) NovaCyan else MaterialTheme.colorScheme.primary,
                    highlighted = pack.hasLottie,
                    width = 0.7.dp,
                  )
                } else {
                  BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .then(if (liquidGlass) Modifier.novaLiquidGlassSheen(intensity = 0.45f) else Modifier)
                  .testTag("market_pack_card_${pack.id}"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Surface(
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                      modifier = Modifier.size(40.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(pack.badgeEmoji, fontSize = 20.sp)
                      }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = pack.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f, fill = false),
                        )
                        if (pack.hasLottie) {
                          Surface(
                            color = NovaCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                          ) {
                            Text(
                              text = "LOTTIE",
                              fontSize = 9.sp,
                              fontWeight = FontWeight.Bold,
                              color = NovaCyan,
                              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                          }
                        } else if (pack.hasAnimated) {
                          Surface(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                          ) {
                            Text(
                              text = "ANIM",
                              fontSize = 9.sp,
                              fontWeight = FontWeight.Bold,
                              color = MaterialTheme.colorScheme.tertiary,
                              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                          }
                        }
                      }
                      Text(
                        text = buildString {
                          append(pack.authorName)
                          if (pack.stickerCount > 0) append(" • ${pack.stickerCount} шт.")
                          append(" • ${pack.downloadCount} скач.")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (isMine) {
                      IconButton(
                        onClick = { onDeletePack(pack) },
                        modifier = Modifier.testTag("market_delete_btn_${pack.id}"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Delete,
                          contentDescription = "Удалить свой пак из Маркета",
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }

                  if (pack.description.isNotBlank()) {
                    Text(
                      text = pack.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  if (previewItems.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      items(previewItems, key = { "mprev_${pack.id}_${it.id}" }) { stk ->
                        when {
                          stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 54.dp)
                          stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(
                            inlineBase64 = stk.inlineBase64,
                            label = stk.label,
                            size = 54.dp,
                          )
                          else -> NovaCustomEmojiStickerArtwork(stk, size = 54.dp, animateBounce = false)
                        }
                      }
                    }
                  }

                  if (pack.tags.isNotEmpty()) {
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      pack.tags.forEach { tag ->
                        Surface(
                          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                          shape = RoundedCornerShape(8.dp),
                          modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTag = if (selectedTag == tag) null else tag },
                        ) {
                          Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    TextButton(
                      onClick = { onToggleLikePack(pack) },
                      modifier = Modifier.testTag("market_like_btn_${pack.id}"),
                    ) {
                      Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Убрать лайк" else "Поставить лайк",
                        tint = if (isLiked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("${pack.likedBy.size}")
                    }
                    if (isInstalled) {
                      OutlinedButton(
                        onClick = { onDownloadPack(pack) },
                        modifier = Modifier
                          .heightIn(min = 48.dp)
                          .testTag("market_download_btn_${pack.id}"),
                      ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Установлен")
                      }
                    } else {
                      Button(
                        onClick = { onDownloadPack(pack) },
                        modifier = Modifier
                          .heightIn(min = 48.dp)
                          .testTag("market_download_btn_${pack.id}"),
                      ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Скачать")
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
  }

  if (showPublishDialog) {
    PublishToMarketDialog(
      packs = customStickerPacks,
      onDismiss = { showPublishDialog = false },
      onConfirm = { pack, desc, tags ->
        showPublishDialog = false
        onPublishPack(pack, desc, tags)
      },
    )
  }
}

@Composable
private fun PublishToMarketDialog(
  packs: List<CustomStickerPack>,
  onDismiss: () -> Unit,
  onConfirm: (CustomStickerPack, String, List<String>) -> Unit,
) {
  var selectedPackId by remember(packs) { mutableStateOf(packs.firstOrNull()?.id.orEmpty()) }
  var description by remember { mutableStateOf("") }
  var tagsInput by remember { mutableStateOf("") }
  val selectedPack = packs.firstOrNull { it.id == selectedPackId }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Public, contentDescription = null, tint = NovaCyan)
        Text("Публикация в Маркет")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Выберите один из ваших стикерпаков — он станет доступен для поиска и загрузки всем пользователям Notechat.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
          items(packs, key = { "pub_${it.id}" }) { pack ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { selectedPackId = pack.id }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selectedPackId == pack.id,
                onClick = { selectedPackId = pack.id },
              )
              Text(
                text = "${pack.badgeEmoji} ${pack.title} (${pack.stickers.size} шт.)",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it.take(200) },
          label = { Text("Описание (необязательно)") },
          maxLines = 2,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("market_publish_desc_input"),
        )
        OutlinedTextField(
          value = tagsInput,
          onValueChange = { tagsInput = it.take(120) },
          label = { Text("Теги через запятую (коты, lottie, мемы)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("market_publish_tags_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (selectedPack != null) {
            val tags = StickerPackTagStore.parseCsvTags(tagsInput)
            onConfirm(selectedPack, description, tags)
          }
        },
        enabled = selectedPack != null,
        modifier = Modifier.testTag("market_publish_confirm_button"),
      ) {
        Text("Опубликовать")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Отмена")
      }
    },
  )
}
