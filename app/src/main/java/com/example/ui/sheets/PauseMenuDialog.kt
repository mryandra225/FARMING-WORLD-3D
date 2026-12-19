package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentSurface
import com.example.ui.theme.SproutTint

@Composable
fun PauseMenuDialog(
    onResume: () -> Unit,
    onManualSave: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToMenu: () -> Unit,
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA6161F18))
            .clickable(onClick = onResume)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ParchmentSurface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .widthIn(min = 320.dp, max = 420.dp)
                .clickable(enabled = false) {}
                .testTag("pause_menu_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Permainan Dijeda", style = MaterialTheme.typography.headlineSmall, color = InkDark)
                Text(
                    text = "Progres tersimpan lokal secara otomatis di perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                HorizontalDivider(color = DividerWarm)

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lanjutkan", style = MaterialTheme.typography.labelLarge)
                }

                FilledTonalButton(
                    onClick = {
                        onManualSave()
                        onResume()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = SproutTint, contentColor = InkDark),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_save_button")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan Game", style = MaterialTheme.typography.labelLarge)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pengaturan", style = MaterialTheme.typography.labelLarge)
                    }
                    FilledTonalButton(
                        onClick = onBackToMenu,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_menu_button")
                    ) {
                        Icon(Icons.Rounded.Home, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Menu Utama", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = onExitApp,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button")
                ) {
                    Icon(Icons.Rounded.ExitToApp, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Keluar dari Game", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ConfirmNewGameDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA6161F18))
            .clickable(onClick = onCancel)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ParchmentSurface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .widthIn(min = 320.dp, max = 440.dp)
                .clickable(enabled = false) {}
                .testTag("confirm_new_game_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(24.dp))
                    Text("Hapus Save & Mulai Baru?", style = MaterialTheme.typography.titleLarge, color = InkDark)
                }
                Text(
                    text = "Progres saat ini (Coins, tanaman, bangunan, hewan, kendaraan, misi, dan riwayat) akan dihapus lalu dimulai ulang dengan 5.000 Coins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_new_game_cancel")
                    ) {
                        Text("Batal", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_new_game_yes")
                    ) {
                        Text("Hapus & Mulai", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
