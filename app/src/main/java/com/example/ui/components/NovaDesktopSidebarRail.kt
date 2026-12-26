package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DirectoryProfile
import com.example.data.model.UserStatus
import com.example.ui.theme.NovaCyan

/**
 * Persistent PC / Desktop left navigation sidebar rail for expanded windows and ChromeOS.
 * Replaces the floating mobile orb on wide viewports with labeled sections, hover states,
 * live network indicator, shortcut badges, and quick utility launchers.
 */
@Composable
fun <T> NovaDesktopSidebarRail(
  destinations: List<NavOrbDestination<T>>,
  selectedKey: T,
  onSelect: (T) -> Unit,
  myProfile: DirectoryProfile?,
  isNetworkAvailable: Boolean,
  isExpanded: Boolean,
  onToggleExpanded: () -> Unit,
  onOpenShortcuts: () -> Unit,
  onOpenStickers: () -> Unit,
  onOpenMusicPlayer: (() -> Unit)? = null,
  onOpenProfile: () -> Unit,
  animatedAvatarsEnabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val copy = rememberNovaDesktopCopy()
  val targetWidth by animateDpAsState(
    targetValue = if (isExpanded) 216.dp else 72.dp,
    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
    label = "desktop_rail_width",
  )

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    tonalElevation = 1.dp,
    modifier = modifier
      .width(targetWidth)
      .fillMaxHeight()
      .testTag("desktop_sidebar_rail"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(vertical = 12.dp, horizontal = if (isExpanded) 10.dp else 8.dp),
      horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally,
    ) {
      // Brand + Desktop badge
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = if (isExpanded) 6.dp else 0.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isExpanded) Arrangement.spacedBy(10.dp) else Arrangement.Center,
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, NovaCyan),
              ),
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.ChatBubble,
            contentDescription = "Notechat",
            tint = Color.White,
            modifier = Modifier.size(19.dp),
          )
        }
        AnimatedVisibility(
          visible = isExpanded,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Notechat",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = copy.desktopBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Live profile & connection pill
      val profileInteraction = remember { MutableInteractionSource() }
      val profileHovered by profileInteraction.collectIsHoveredAsState()
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (profileHovered) {
          MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
          MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
          .fillMaxWidth()
          .hoverable(profileInteraction)
          .pointerHoverIcon(PointerIcon.Hand)
          .clip(RoundedCornerShape(14.dp))
          .clickable(interactionSource = profileInteraction, indication = null, onClick = onOpenProfile)
          .testTag("desktop_rail_profile_card"),
      ) {
        Row(
          modifier = Modifier.padding(
            horizontal = if (isExpanded) 8.dp else 6.dp,
            vertical = 8.dp,
          ),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = if (isExpanded) Arrangement.spacedBy(10.dp) else Arrangement.Center,
        ) {
          NovaAvatar(
            displayName = myProfile?.displayName?.ifBlank { "Notechat" } ?: "Notechat",
            avatarUrl = myProfile?.avatarUrl.orEmpty(),
            avatarPreset = myProfile?.avatarPreset.orEmpty().ifBlank { "nova_cyan" },
            status = if (isNetworkAvailable) UserStatus.fromRaw(myProfile?.status) else UserStatus.INVISIBLE,
            isOnline = isNetworkAvailable,
            size = 34.dp,
            showStatusBadge = true,
            animatePulse = animatedAvatarsEnabled,
            badgeBorderColor = MaterialTheme.colorScheme.surfaceContainer,
          )
          if (isExpanded) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = myProfile?.displayName?.ifBlank { "Notechat User" } ?: "Notechat User",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isNetworkAvailable) Color(0xFF10B981) else Color(0xFFEF4444)),
                )
                Text(
                  text = if (isNetworkAvailable) copy.onlineShort else copy.offlineShort,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
      Spacer(modifier = Modifier.height(10.dp))

      // Scrollable navigation items
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        destinations.forEachIndexed { index, dest ->
          val selected = dest.key == selectedKey
          val interaction = remember { MutableInteractionSource() }
          val isHovered by interaction.collectIsHoveredAsState()
          val containerColor = when {
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
            isHovered -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f)
            else -> Color.Transparent
          }
          val contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .hoverable(interaction)
              .pointerHoverIcon(PointerIcon.Hand)
              .clip(RoundedCornerShape(14.dp))
              .clickable(interactionSource = interaction, indication = null) {
                onSelect(dest.key)
              }
              .testTag(dest.testTag),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isExpanded) 12.dp else 0.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = if (isExpanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
            ) {
              if (selected && !isExpanded) {
                Box(
                  modifier = Modifier
                    .size(3.dp, 20.dp)
                    .clip(CircleShape)
                    .background(dest.accentColor),
                )
              }
              Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = dest.label,
                tint = if (selected) dest.accentColor else contentColor,
                modifier = Modifier.size(22.dp),
              )
              if (isExpanded) {
                Text(
                  text = dest.label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = contentColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                if (index < 5) {
                  Text(
                    text = "Ctrl+${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                  )
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
      Spacer(modifier = Modifier.height(8.dp))

      // Desktop utility buttons
      if (onOpenMusicPlayer != null) {
        DesktopRailUtilityRow(
          icon = Icons.Outlined.MusicNote,
          label = copy.musicLabel,
          isExpanded = isExpanded,
          onClick = onOpenMusicPlayer,
          testTag = "desktop_rail_music_button",
        )
      }
      DesktopRailUtilityRow(
        icon = Icons.Outlined.SentimentSatisfiedAlt,
        label = copy.stickersLabel,
        isExpanded = isExpanded,
        onClick = onOpenStickers,
        testTag = "desktop_rail_stickers_button",
      )
      DesktopRailUtilityRow(
        icon = Icons.Outlined.Keyboard,
        label = copy.shortcutsButton,
        isExpanded = isExpanded,
        onClick = onOpenShortcuts,
        testTag = "desktop_rail_shortcuts_button",
      )
      DesktopRailUtilityRow(
        icon = if (isExpanded) {
          Icons.AutoMirrored.Outlined.KeyboardArrowLeft
        } else {
          Icons.AutoMirrored.Outlined.KeyboardArrowRight
        },
        label = if (isExpanded) copy.collapseSidebar else copy.expandSidebar,
        isExpanded = isExpanded,
        onClick = onToggleExpanded,
        testTag = "desktop_rail_toggle_button",
      )
    }
  }
}

@Composable
private fun DesktopRailUtilityRow(
  icon: ImageVector,
  label: String,
  isExpanded: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val interaction = remember { MutableInteractionSource() }
  val isHovered by interaction.collectIsHoveredAsState()
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (isHovered) {
      MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
      Color.Transparent
    },
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .hoverable(interaction)
      .pointerHoverIcon(PointerIcon.Hand)
      .clip(RoundedCornerShape(12.dp))
      .clickable(interactionSource = interaction, indication = null, onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = if (isExpanded) 12.dp else 0.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = if (isExpanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      if (isExpanded) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
