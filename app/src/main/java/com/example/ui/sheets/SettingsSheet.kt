package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.datastore.GameSettings
import com.example.data.local.datastore.GraphicsQuality
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentSurface
import com.example.ui.theme.SproutTint

@Composable
fun SettingsSheet(
    settings: GameSettings,
    onQualityChange: (GraphicsQuality) -> Unit,
    onFpsChange: (Int) -> Unit,
    onShadowsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onMusicChange: (Boolean) -> Unit,
    onPanSensitivityChange: (Float) -> Unit,
    onGridDebugChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99161F18))
            .clickable(onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ParchmentSurface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .widthIn(max = 580.dp)
                .clickable(enabled = false) {}
                .testTag("settings_sheet")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkDark
                        )
                        Text(
                            text = stringResource(R.string.settings_saved_offline),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup pengaturan", tint = InkDark)
                    }
                }

                HorizontalDivider(color = DividerWarm)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.settings_quality), style = MaterialTheme.typography.titleSmall, color = InkDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.quality == q,
                                onClick = { onQualityChange(q) },
                                label = { Text(q.labelId) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SproutTint,
                                    selectedLabelColor = InkDark
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("quality_${q.name.lowercase()}")
                            )
                        }
                    }
                    Text(stringResource(R.string.settings_quality_hint), style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_fps), style = MaterialTheme.typography.titleSmall, color = InkDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { fps ->
                            FilterChip(
                                selected = settings.targetFps == fps,
                                onClick = { onFpsChange(fps) },
                                label = { Text("$fps FPS") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SproutTint,
                                    selectedLabelColor = InkDark
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("fps_$fps")
                            )
                        }
                    }
                }

                ToggleRow(
                    title = stringResource(R.string.settings_shadows),
                    subtitle = stringResource(R.string.settings_shadows_desc),
                    checked = settings.shadowsEnabled,
                    onCheckedChange = onShadowsChange,
                    testTag = "toggle_shadows"
                )

                ToggleRow(
                    title = "Efek Suara (SFX)",
                    subtitle = "Suara umpan balik saat bertani, bertransaksi, & klaim hadiah",
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundChange,
                    testTag = "toggle_sound"
                )

                ToggleRow(
                    title = "Musik Latar",
                    subtitle = "Preferensi musik latar (tersimpan lokal di DataStore)",
                    checked = settings.musicEnabled,
                    onCheckedChange = onMusicChange,
                    testTag = "toggle_music"
                )

                ToggleRow(
                    title = stringResource(R.string.settings_grid_debug),
                    subtitle = stringResource(R.string.settings_grid_debug_desc),
                    checked = settings.showGridDebug,
                    onCheckedChange = onGridDebugChange,
                    testTag = "toggle_grid_debug"
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.settings_pan_sensitivity), style = MaterialTheme.typography.titleSmall, color = InkDark)
                        Text(
                            text = String.format("%.1f×", settings.panSensitivity),
                            style = MaterialTheme.typography.labelLarge,
                            color = MeadowGreen
                        )
                    }
                    Slider(
                        value = settings.panSensitivity,
                        onValueChange = onPanSensitivityChange,
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(
                            thumbColor = MeadowGreen,
                            activeTrackColor = MeadowGreen
                        ),
                        modifier = Modifier.testTag("slider_pan_sensitivity")
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkDark)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MeadowGreen),
            modifier = Modifier.testTag(testTag)
        )
    }
}
