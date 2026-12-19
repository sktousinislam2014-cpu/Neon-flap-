package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ArenaPalette
import com.example.model.BirdSkin
import com.example.model.GameHudState
import com.example.model.GameMode
import com.example.ui.theme.NeonMuted
import com.example.ui.theme.NeonWhite
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.ShardGold

@Composable
fun HangarOverlay(
  hudState: GameHudState,
  onSelectSkin: (BirdSkin) -> Unit,
  onSelectArena: (ArenaPalette) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = hudState.activeArena
  val progress = hudState.progress

  Box(
    modifier = modifier
      .background(Color(0xA603030D))
      .clickable(onClick = onClose)
      .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    NeonGlassCard(
      borderColor = palette.pipePrimary,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .clickable(enabled = false) {},
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "HANGAR",
              style = MaterialTheme.typography.headlineMedium,
              color = palette.pipePrimary,
            )
            Text(
              text = "${progress.totalGames} flights completed",
              style = MaterialTheme.typography.bodyMedium,
              color = NeonMuted,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ShardCounterPill(count = progress.totalShards)
            NeonIconCircleButton(
              icon = Icons.Rounded.Close,
              contentDescription = "Close hangar",
              tint = NeonWhite,
              testTag = "close_hangar_button",
              onClick = onClose,
            )
          }
        }

        Spacer(Modifier.height(20.dp))

        // Skins section
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.RocketLaunch,
            contentDescription = null,
            tint = palette.pipeSecondary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "FLYER SKINS",
            style = MaterialTheme.typography.labelLarge,
            color = NeonWhite,
          )
        }
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          BirdSkin.entries.chunked(3).forEach { rowSkins ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowSkins.forEach { skin ->
                val unlocked = progress.unlockedSkinIds.contains(skin.id)
                val selected = hudState.activeSkin == skin
                val canAfford = progress.totalShards >= skin.cost
                SkinCard(
                  skin = skin,
                  unlocked = unlocked,
                  selected = selected,
                  canAfford = canAfford,
                  modifier = Modifier.weight(1f),
                  onClick = { onSelectSkin(skin) },
                )
              }
              repeat(3 - rowSkins.size) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }

        Spacer(Modifier.height(22.dp))

        // Arena Themes section
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Palette,
            contentDescription = null,
            tint = palette.pipePrimary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "ARENA THEMES",
            style = MaterialTheme.typography.labelLarge,
            color = NeonWhite,
          )
        }
        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ArenaPalette.entries.forEach { arena ->
            val selected = hudState.activeArena == arena
            Surface(
              onClick = { onSelectArena(arena) },
              shape = RoundedCornerShape(14.dp),
              color = NightSurfaceElevated.copy(alpha = if (selected) 0.95f else 0.55f),
              border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) arena.pipePrimary else Color.White.copy(alpha = 0.14f),
              ),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 66.dp)
                .testTag("arena_${arena.id}_chip"),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                      Brush.horizontalGradient(
                        listOf(arena.skyBottom, arena.pipeSecondary, arena.pipePrimary),
                      ),
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                  text = arena.displayName,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) arena.pipePrimary else NeonWhite,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        // Top Runs & Best Scores
        if (progress.topRuns.isNotEmpty() || progress.bestScores.values.any { it > 0 }) {
          Spacer(Modifier.height(22.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = null,
              tint = ShardGold,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "BEST RECORDS",
              style = MaterialTheme.typography.labelLarge,
              color = NeonWhite,
            )
          }
          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GameMode.entries.forEach { mode ->
              val best = progress.bestScores[mode] ?: 0
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightSurfaceElevated.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.weight(1f),
              ) {
                Column(
                  modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonMuted,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = best.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (mode == hudState.activeMode) palette.pipePrimary else NeonWhite,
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

@Composable
private fun SkinCard(
  skin: BirdSkin,
  unlocked: Boolean,
  selected: Boolean,
  canAfford: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val borderColor = when {
    selected -> skin.primary
    unlocked -> skin.primary.copy(alpha = 0.38f)
    canAfford -> ShardGold.copy(alpha = 0.72f)
    else -> Color.White.copy(alpha = 0.12f)
  }

  Surface(
    onClick = onClick,
    enabled = unlocked || canAfford,
    shape = RoundedCornerShape(16.dp),
    color = NightSurfaceElevated.copy(alpha = if (selected) 0.96f else 0.58f),
    border = BorderStroke(if (selected) 2.dp else 1.2.dp, borderColor),
    modifier = modifier
      .heightIn(min = 108.dp)
      .testTag("skin_${skin.id}_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(Color(0x66060612)),
        contentAlignment = Alignment.Center,
      ) {
        SkinPreviewBadge(
          skin = skin,
          modifier = Modifier.size(46.dp),
        )
        if (selected) {
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .size(18.dp)
              .clip(CircleShape)
              .background(skin.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = "Equipped",
              tint = Color(0xFF060612),
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = skin.displayName,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) skin.primary else NeonWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(2.dp))
      if (unlocked) {
        Text(
          text = if (selected) "EQUIPPED" else "EQUIP",
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) skin.primary else NeonMuted,
        )
      } else {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Locked",
            tint = if (canAfford) ShardGold else NeonMuted,
            modifier = Modifier.size(11.dp),
          )
          Text(
            text = "${skin.cost} ◆",
            style = MaterialTheme.typography.labelSmall,
            color = if (canAfford) ShardGold else NeonMuted,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
