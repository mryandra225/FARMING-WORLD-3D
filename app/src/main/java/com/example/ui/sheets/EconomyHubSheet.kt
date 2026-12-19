package com.example.ui.sheets

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.VehicleType
import com.example.gameplay.system.EconomySystem
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HarvestGoldDark
import com.example.ui.theme.HarvestGoldLight
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentSurface
import com.example.ui.theme.SproutTint

enum class EconomyHubTab(val label: String, val icon: ImageVector) {
    SEEDS("Benih", Icons.Rounded.Grass),
    FERTILIZER("Pupuk", Icons.Rounded.Eco),
    TOOLS("Peralatan", Icons.Rounded.Build),
    BUILDINGS("Bangunan", Icons.Rounded.HomeWork),
    ANIMALS("Hewan", Icons.Rounded.Pets),
    VEHICLES("Kendaraan", Icons.Rounded.Agriculture),
    WAREHOUSE("Gudang", Icons.Rounded.Inventory2),
    HISTORY("Riwayat", Icons.Rounded.History)
}

@Composable
fun EconomyHubSheet(
    farm: FarmSnapshot,
    initialTab: EconomyHubTab = EconomyHubTab.SEEDS,
    onBuySeed: (CropType, Int) -> Unit,
    onBuyFertilizer: (FertilizerType, Int) -> Unit,
    onBuyTool: (ToolItemType) -> Unit,
    onSellHarvest: (CropType, Int) -> Unit,
    onSellAnimalProduct: (AnimalProductType, Int) -> Unit,
    onStartBuildPlacement: (BuildingType) -> Unit,
    onUpgradeBuilding: (String) -> Unit,
    onCollectBuildingProduct: (String) -> Unit,
    onBuyAnimal: (AnimalType) -> Unit,
    onFeedAnimal: (String) -> Unit,
    onUpgradeAnimal: (String) -> Unit,
    onCollectAnimalProduct: (String) -> Unit,
    onBuyVehicle: (VehicleType) -> Unit,
    onUpgradeVehicle: (VehicleType) -> Unit,
    onDriveVehicle: (VehicleType) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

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
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f)
                .widthIn(max = 960.dp)
                .clickable(enabled = false) {}
                .testTag("economy_hub_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header with balance & close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Toko, Peternakan & Gudang",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkDark
                        )
                        Text(
                            text = "Kelola benih, pupuk, alat, bangunan, ternak, kendaraan, dan hasil panen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HarvestGoldLight,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = HarvestGoldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${EconomySystem.formatCoins(farm.coins)} Coins",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = InkDark
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("economy_hub_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup toko dan gudang",
                                tint = InkDark
                            )
                        }
                    }
                }

                // Horizontal scrollable tab chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EconomyHubTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            leadingIcon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) MeadowGreen else InkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SproutTint,
                                selectedLabelColor = InkDark
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hub_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = DividerWarm)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (activeTab) {
                        EconomyHubTab.SEEDS -> SeedsShopTab(
                            farm = farm,
                            onBuySeed = onBuySeed
                        )
                        EconomyHubTab.FERTILIZER -> FertilizerShopTab(
                            farm = farm,
                            onBuyFertilizer = onBuyFertilizer
                        )
                        EconomyHubTab.TOOLS -> ToolsShopTab(
                            farm = farm,
                            onBuyTool = onBuyTool
                        )
                        EconomyHubTab.BUILDINGS -> BuildingsTab(
                            farm = farm,
                            onStartBuildPlacement = onStartBuildPlacement,
                            onUpgradeBuilding = onUpgradeBuilding,
                            onCollectBuildingProduct = onCollectBuildingProduct
                        )
                        EconomyHubTab.ANIMALS -> AnimalsTab(
                            farm = farm,
                            onBuyAnimal = onBuyAnimal,
                            onFeedAnimal = onFeedAnimal,
                            onUpgradeAnimal = onUpgradeAnimal,
                            onCollectAnimalProduct = onCollectAnimalProduct
                        )
                        EconomyHubTab.VEHICLES -> VehiclesTab(
                            farm = farm,
                            onBuyVehicle = onBuyVehicle,
                            onUpgradeVehicle = onUpgradeVehicle,
                            onDriveVehicle = { type ->
                                onDriveVehicle(type)
                                onDismiss()
                            }
                        )
                        EconomyHubTab.WAREHOUSE -> WarehouseInventoryTab(
                            farm = farm,
                            onSellHarvest = onSellHarvest,
                            onSellAnimalProduct = onSellAnimalProduct
                        )
                        EconomyHubTab.HISTORY -> TransactionHistoryTab(
                            transactions = farm.transactions
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
