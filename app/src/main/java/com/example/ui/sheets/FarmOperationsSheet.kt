package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gameplay.model.AchievementId
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.MissionId
import com.example.gameplay.system.EconomySystem
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldLight
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentSurface
import com.example.ui.theme.SproutTint

private enum class OperationsTab(val label: String, val icon: ImageVector) {
    MISSIONS("Misi Harian", Icons.Rounded.TaskAlt),
    ACHIEVEMENTS("Achievement", Icons.Rounded.EmojiEvents),
    STATS("Statistik", Icons.Rounded.Assessment),
    SAVE_BACKUP("Simpan & Backup", Icons.Rounded.Save)
}

@Composable
fun FarmOperationsSheet(
    farm: FarmSnapshot,
    onClaimMission: (MissionId) -> Unit,
    onClaimAchievement: (AchievementId) -> Unit,
    onManualSave: () -> Unit,
    onLoadGame: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onRequestNewGame: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableStateOf(OperationsTab.MISSIONS) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99161F18))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ParchmentSurface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .widthIn(max = 860.dp)
                .clickable(enabled = false) {}
                .testTag("farm_operations_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Progres, Misi & Penyimpanan",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkDark
                        )
                        Text(
                            text = "Level ${farm.stats.level} • XP ${farm.stats.xp}/${farm.stats.xpToNextLevel} • 100% Lokal (Offline)",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("operations_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup progres", tint = InkDark)
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OperationsTab.entries.forEach { t ->
                        val selected = tab == t
                        FilterChip(
                            selected = selected,
                            onClick = { tab = t },
                            leadingIcon = {
                                Icon(
                                    imageVector = t.icon,
                                    contentDescription = null,
                                    tint = if (selected) MeadowGreen else InkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(t.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SproutTint,
                                selectedLabelColor = InkDark
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ops_tab_${t.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = DividerWarm)

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    when (tab) {
                        OperationsTab.MISSIONS -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(farm.missions) { mp ->
                                    ProgressRewardCard(
                                        title = mp.mission.title,
                                        subtitle = "Hadiah: +${mp.mission.rewardCoins} Coins • +${mp.mission.rewardXp} XP",
                                        progress = mp.progress,
                                        target = mp.mission.targetCount,
                                        claimed = mp.claimed,
                                        onClaim = { onClaimMission(mp.mission) },
                                        testTag = "claim_mission_${mp.mission.name.lowercase()}"
                                    )
                                }
                            }
                        }
                        OperationsTab.ACHIEVEMENTS -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(farm.achievements) { ap ->
                                    ProgressRewardCard(
                                        title = ap.achievement.title,
                                        subtitle = "${ap.achievement.description} (+${ap.achievement.rewardCoins} Coins)",
                                        progress = ap.progress,
                                        target = ap.achievement.targetCount,
                                        claimed = ap.claimed,
                                        onClaim = { onClaimAchievement(ap.achievement) },
                                        testTag = "claim_ach_${ap.achievement.name.lowercase()}"
                                    )
                                }
                            }
                        }
                        OperationsTab.STATS -> {
                            val s = farm.stats
                            val statItems = listOf(
                                "Level Pemain" to "Lv.${s.level} (${s.xp}/${s.xpToNextLevel} XP)",
                                "Lahan Dibajak" to "${s.totalPlowed} kali",
                                "Benih Ditanam" to "${s.totalPlanted} kali",
                                "Tanaman Disiram" to "${s.totalWatered} kali",
                                "Total Hasil Panen" to "${s.totalHarvested} unit",
                                "Total Pendapatan" to "${EconomySystem.formatCoins(s.totalEarnedCoins)} Coins",
                                "Ternak Diberi Makan" to "${s.totalAnimalFed} kali",
                                "Produk Diambil" to "${s.totalProductsCollected} unit",
                                "Bangunan Dimiliki" to "${farm.buildings.size} unit",
                                "Hewan Ternak" to "${farm.animals.size} ekor",
                                "Kendaraan" to "${farm.vehicles.size} unit",
                                "Riwayat Transaksi" to "${farm.transactions.size} catatan"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                LinearProgressIndicator(
                                    progress = { (s.xp.toFloat() / s.xpToNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    color = MeadowGreen,
                                    trackColor = ParchmentMuted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 180.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(statItems) { (label, value) ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = ParchmentCard,
                                            modifier = Modifier.border(1.dp, DividerWarm, RoundedCornerShape(14.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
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
                                }
                            }
                        }
                        OperationsTab.SAVE_BACKUP -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SproutTint,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Auto-save aktif setiap beberapa detik dan saat aplikasi dijeda. Anda juga dapat menyimpan manual atau membuat backup lokal ber-checksum SHA-256.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkDark,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onManualSave,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen, contentColor = Color.White),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("ops_manual_save_button")
                                    ) {
                                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Simpan Manual", style = MaterialTheme.typography.labelLarge)
                                    }
                                    FilledTonalButton(
                                        onClick = onLoadGame,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = HarvestGoldLight, contentColor = InkDark),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("ops_load_game_button")
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Muat Save Terakhir", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilledTonalButton(
                                        onClick = onCreateBackup,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = SproutTint, contentColor = InkDark),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("ops_backup_button")
                                    ) {
                                        Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Buat Backup Lokal", style = MaterialTheme.typography.labelLarge)
                                    }
                                    FilledTonalButton(
                                        onClick = onRestoreBackup,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = ParchmentCard, contentColor = InkDark),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("ops_restore_backup_button")
                                    ) {
                                        Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pulihkan Backup", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                HorizontalDivider(color = DividerWarm)

                                OutlinedButton(
                                    onClick = onRequestNewGame,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("ops_new_game_button")
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mulai Permainan Baru (Hapus Save Saat Ini)", style = MaterialTheme.typography.labelLarge)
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
private fun ProgressRewardCard(
    title: String,
    subtitle: String,
    progress: Int,
    target: Int,
    claimed: Boolean,
    onClaim: () -> Unit,
    testTag: String
) {
    val ratio = (progress.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
    val complete = progress >= target
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (complete && !claimed) HarvestGold else DividerWarm, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = InkDark)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = if (complete) HarvestGold else MeadowGreen,
                        trackColor = ParchmentMuted,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "${progress.coerceAtMost(target)}/$target",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = InkDark
                    )
                }
            }
            if (claimed) {
                Surface(shape = RoundedCornerShape(10.dp), color = SproutTint) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = MeadowGreen, modifier = Modifier.size(16.dp))
                        Text("Selesai", style = MaterialTheme.typography.labelMedium, color = InkDark)
                    }
                }
            } else {
                Button(
                    onClick = onClaim,
                    enabled = complete,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Text("Klaim", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
