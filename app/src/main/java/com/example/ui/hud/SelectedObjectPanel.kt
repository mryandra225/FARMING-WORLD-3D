package com.example.ui.hud

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.world.WorldObjectSpec
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.PlotStatus
import com.example.rendering.api.AssetSource
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldLight
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.SkyWater
import com.example.ui.theme.SkyWaterSoft
import com.example.ui.theme.SoilBrown
import com.example.ui.theme.SproutTint

@Composable
fun SelectedObjectPanel(
    worldObject: WorldObjectSpec,
    plotState: PlotState?,
    assetSource: AssetSource?,
    showGridDebug: Boolean,
    fertilizerCount: Int,
    onPlow: () -> Unit,
    onOpenSeedPicker: () -> Unit,
    onWater: () -> Unit,
    onFertilize: () -> Unit,
    onHarvest: () -> Unit,
    onOpenInventory: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ParchmentCard.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(min = 320.dp, max = 560.dp)
            .testTag("selected_object_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val badgeColor = when {
                        plotState?.status == PlotStatus.READY_TO_HARVEST -> HarvestGoldLight
                        plotState != null -> SproutTint
                        else -> ParchmentMuted
                    }
                    Surface(shape = CircleShape, color = badgeColor) {
                        Icon(
                            imageVector = if (plotState != null) Icons.Rounded.Grass else Icons.Rounded.Park,
                            contentDescription = null,
                            tint = InkDark,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = worldObject.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkDark
                            )
                            val statusText = plotState?.status?.labelId ?: worldObject.category.labelId
                            val statusBg = when (plotState?.status) {
                                PlotStatus.READY_TO_HARVEST -> HarvestGold
                                PlotStatus.GROWING, PlotStatus.PLANTED -> SproutTint
                                PlotStatus.PLOWED -> Color(0xFFEAD7BE)
                                else -> ParchmentMuted
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusBg
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (showGridDebug) {
                            Text(
                                text = "Grid (${worldObject.gridCoord.x}, ${worldObject.gridCoord.z}) • ${assetSource?.labelId ?: "Model GLB"} • ${worldObject.modelName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("selected_panel_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup panel",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (plotState != null) {
                // Crop growth & moisture status bar
                val crop = plotState.cropType
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (crop != null) {
                        Row(
                            modifier = Modifier.weight(1.2f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(crop.accentHex))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${crop.displayName} (Tahap ${plotState.visualStage}/${crop.growthStages})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkDark
                                    )
                                    Text(
                                        text = "${(plotState.growthProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MeadowGreen
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { plotState.growthProgress.coerceIn(0f, 1f) },
                                    color = if (plotState.status == PlotStatus.READY_TO_HARVEST) HarvestGold else MeadowGreen,
                                    trackColor = ParchmentMuted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }

                    // Soil moisture meter
                    Row(
                        modifier = Modifier.weight(0.8f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = SkyWater,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Air ${(plotState.moisture * 100).toInt()}%" + if (plotState.fertilized) " • Dipupuk" else "",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = InkMuted
                            )
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { plotState.moisture.coerceIn(0f, 1f) },
                                color = SkyWater,
                                trackColor = SkyWaterSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                // Real working farming action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (plotState.status == PlotStatus.EMPTY) {
                        ActionButton(
                            label = "Bajak",
                            icon = Icons.Rounded.Agriculture,
                            container = SoilBrown,
                            content = Color.White,
                            onClick = onPlow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_plow_button")
                        )
                    }
                    if (plotState.status == PlotStatus.PLOWED) {
                        ActionButton(
                            label = "Pilih Benih & Tanam",
                            icon = Icons.Rounded.Grass,
                            container = MeadowGreen,
                            content = Color.White,
                            onClick = onOpenSeedPicker,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("action_plant_button")
                        )
                    }
                    if (plotState.status == PlotStatus.READY_TO_HARVEST) {
                        ActionButton(
                            label = "Panen Sekarang",
                            icon = Icons.Rounded.AutoAwesome,
                            container = HarvestGold,
                            content = InkDark,
                            onClick = onHarvest,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("action_harvest_button")
                        )
                    }
                    if (plotState.status != PlotStatus.EMPTY) {
                        FilledTonalButton(
                            onClick = onWater,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SkyWaterSoft,
                                contentColor = InkDark
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("action_water_button")
                        ) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = SkyWater, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Siram", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (plotState.status == PlotStatus.PLANTED || plotState.status == PlotStatus.GROWING) {
                        FilledTonalButton(
                            onClick = onFertilize,
                            enabled = !plotState.fertilized && fertilizerCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = HarvestGoldLight,
                                contentColor = InkDark
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("action_fertilize_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (plotState.fertilized) "Dipupuk" else "Pupuk",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                // Non-plot world object inspector
                Text(
                    text = worldObject.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
                if (worldObject.id == "storage_shed") {
                    ActionButton(
                        label = "Buka Gudang & Pasar",
                        icon = Icons.Rounded.Inventory2,
                        container = HarvestGold,
                        content = InkDark,
                        onClick = onOpenInventory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shed_open_inventory_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        modifier = modifier.height(48.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}
