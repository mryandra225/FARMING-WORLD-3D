package com.example.ui.hud

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.GameSpeed
import com.example.gameplay.system.EconomySystem
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldDark
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.SproutTint

@Composable
fun TopHudBar(
    farm: FarmSnapshot,
    gameSpeed: GameSpeed,
    onSelectSpeed: (GameSpeed) -> Unit,
    onOpenEconomyHub: () -> Unit,
    onOpenOperations: () -> Unit,
    onOpenPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val claimableCount = farm.missions.count { it.isComplete && !it.claimed } +
        farm.achievements.count { it.isComplete && !it.claimed }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pause / Menu button
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ParchmentCard.copy(alpha = 0.94f),
            shadowElevation = 3.dp
        ) {
            IconButton(
                onClick = onOpenPause,
                modifier = Modifier.testTag("hud_pause_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Menu jeda",
                    tint = InkDark,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Day/Clock + Speed selector
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ParchmentCard.copy(alpha = 0.94f),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MeadowGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "H${farm.day} • ${farm.formattedTime}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = InkDark
                )
                Spacer(Modifier.width(2.dp))
                GameSpeed.entries.forEach { spd ->
                    val active = spd == gameSpeed
                    Surface(
                        onClick = { onSelectSpeed(spd) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MeadowGreen else Color.Transparent,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("speed_${spd.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (spd == GameSpeed.PAUSED) {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = spd.label,
                                    tint = if (active) Color.White else InkDark,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Text(
                                    text = spd.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else InkDark
                                )
                            }
                        }
                    }
                }
            }
        }

        // Level & XP pill
        StatPill(
            icon = Icons.Rounded.Star,
            iconTint = HarvestGoldDark,
            value = "Lv.${farm.stats.level}",
            modifier = Modifier.testTag("hud_level_pill")
        )

        // Coins pill
        StatPill(
            icon = Icons.Rounded.MonetizationOn,
            iconTint = HarvestGoldDark,
            value = EconomySystem.formatCoins(farm.coins),
            modifier = Modifier.testTag("hud_coins_pill")
        )

        // Missions / Save & Backup button
        Surface(
            onClick = onOpenOperations,
            shape = RoundedCornerShape(14.dp),
            color = if (claimableCount > 0) SproutTint else ParchmentCard.copy(alpha = 0.94f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .height(48.dp)
                .testTag("hud_operations_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TaskAlt,
                    contentDescription = "Misi dan simpan",
                    tint = MeadowGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (claimableCount > 0) "Misi ($claimableCount)" else "Misi & Save",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkDark
                )
            }
        }

        // Economy & Farm Hub button
        Surface(
            onClick = onOpenEconomyHub,
            shape = RoundedCornerShape(14.dp),
            color = HarvestGold,
            shadowElevation = 3.dp,
            modifier = Modifier
                .height(48.dp)
                .testTag("hud_economy_hub_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = "Toko dan Gudang",
                    tint = InkDark,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Toko & Gudang",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkDark
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ParchmentCard.copy(alpha = 0.94f),
        shadowElevation = 3.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = InkDark
            )
        }
    }
}
