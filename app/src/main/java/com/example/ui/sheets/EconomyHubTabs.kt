package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.InventoryCategory
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.TransactionRecord
import com.example.gameplay.model.TransactionType
import com.example.gameplay.model.VehicleType
import com.example.gameplay.system.EconomySystem
import com.example.gameplay.system.WorldExpansionSystem
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldLight
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.SkyWater
import com.example.ui.theme.SkyWaterSoft
import com.example.ui.theme.SproutTint

@Composable
internal fun SeedsShopTab(
    farm: FarmSnapshot,
    onBuySeed: (CropType, Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 230.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(CropType.entries) { crop ->
            val stock = farm.seedStock[crop] ?: 0
            HubCard(accentHex = crop.accentHex) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(crop.displayName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                    StockBadge("Stok: $stock", positive = stock > 0)
                }
                Text(
                    text = "${crop.shortNote} • Panen ${crop.harvestYield} • Jual ${crop.sellPrice}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BuyButton(
                        label = "1× (${crop.seedPrice})",
                        enabled = farm.coins >= crop.seedPrice,
                        onClick = { onBuySeed(crop, 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_buy_seed_${crop.id}_1")
                    )
                    BuyButton(
                        label = "5× (${crop.seedPrice * 5})",
                        enabled = farm.coins >= crop.seedPrice * 5,
                        tonal = true,
                        onClick = { onBuySeed(crop, 5) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_buy_seed_${crop.id}_5")
                    )
                }
            }
        }
    }
}

@Composable
internal fun FertilizerShopTab(
    farm: FarmSnapshot,
    onBuyFertilizer: (FertilizerType, Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 250.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(FertilizerType.entries) { fert ->
            val stock = farm.fertilizerStock[fert] ?: 0
            HubCard(accentHex = fert.accentHex) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(fert.displayName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                    StockBadge("Stok: $stock", positive = stock > 0)
                }
                Text(fert.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BuyButton(
                        label = "1× (${fert.price})",
                        enabled = farm.coins >= fert.price,
                        onClick = { onBuyFertilizer(fert, 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_buy_fert_${fert.id}_1")
                    )
                    BuyButton(
                        label = "3× (${fert.price * 3})",
                        enabled = farm.coins >= fert.price * 3,
                        tonal = true,
                        onClick = { onBuyFertilizer(fert, 3) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_buy_fert_${fert.id}_3")
                    )
                }
            }
        }
    }
}

@Composable
internal fun ToolsShopTab(
    farm: FarmSnapshot,
    onBuyTool: (ToolItemType) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 250.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(ToolItemType.entries) { tool ->
            val owned = farm.ownedTools.contains(tool)
            HubCard(accentHex = tool.accentHex) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tool.displayName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                    if (owned) {
                        StockBadge("Dimiliki", positive = true)
                    } else {
                        StockBadge("${tool.price} Coins", positive = farm.coins >= tool.price)
                    }
                }
                Text(tool.effectSummary, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                if (owned) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SproutTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MeadowGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Aktif Permanen", style = MaterialTheme.typography.labelLarge, color = InkDark)
                        }
                    }
                } else {
                    BuyButton(
                        label = "Beli (${EconomySystem.formatCoins(tool.price)})",
                        enabled = farm.coins >= tool.price,
                        onClick = { onBuyTool(tool) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_buy_tool_${tool.id}")
                    )
                }
            }
        }
    }
}

@Composable
internal fun BuildingsTab(
    farm: FarmSnapshot,
    onStartBuildPlacement: (BuildingType) -> Unit,
    onUpgradeBuilding: (String) -> Unit,
    onCollectBuildingProduct: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 260.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(BuildingType.entries) { type ->
            val placed = farm.buildings.firstOrNull { it.type == type }
            HubCard(accentHex = type.accentHex) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(type.displayName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                    if (placed != null) {
                        StockBadge("Lv.${placed.level}", positive = true)
                    } else {
                        StockBadge("${EconomySystem.formatCoins(type.price)} Coins", positive = farm.coins >= type.price)
                    }
                }
                Text(type.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)

                if (placed != null) {
                    if (type.producesProduct != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Produksi ${type.producesProduct.displayName}: ${(placed.productionProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkDark
                            )
                            LinearProgressIndicator(
                                progress = { placed.productionProgress.coerceIn(0f, 1f) },
                                color = if (placed.isProductReady) HarvestGold else MeadowGreen,
                                trackColor = ParchmentMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (type.producesProduct != null) {
                            Button(
                                onClick = { onCollectBuildingProduct(placed.id) },
                                enabled = placed.isProductReady,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarvestGold,
                                    contentColor = InkDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("building_collect_${type.id}")
                            ) {
                                Text("Ambil", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        FilledTonalButton(
                            onClick = { onUpgradeBuilding(placed.id) },
                            enabled = placed.level < 5 && farm.coins >= placed.upgradeCost,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SproutTint,
                                contentColor = InkDark
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("building_upgrade_${type.id}")
                        ) {
                            Icon(Icons.Rounded.Upgrade, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (placed.level >= 5) "Maks" else "Lv+ (${placed.upgradeCost})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = { onStartBuildPlacement(type) },
                        enabled = farm.coins >= type.price,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MeadowGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("building_place_${type.id}")
                    ) {
                        Icon(Icons.Rounded.AddLocationAlt, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pilih Lokasi (${EconomySystem.formatCoins(type.price)})", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimalsTab(
    farm: FarmSnapshot,
    onBuyAnimal: (AnimalType) -> Unit,
    onFeedAnimal: (String) -> Unit,
    onUpgradeAnimal: (String) -> Unit,
    onCollectAnimalProduct: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Beli Ternak Baru (${farm.animals.size}/8 Kandang Terisi)",
                style = MaterialTheme.typography.titleSmall,
                color = InkDark
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimalType.entries.forEach { type ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ParchmentCard,
                        modifier = Modifier
                            .width(205.dp)
                            .border(1.dp, DividerWarm, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(type.accentHex)))
                                Text(type.displayName, style = MaterialTheme.typography.titleSmall, color = InkDark)
                            }
                            Text(
                                text = "Hasil: ${type.productType.displayName} (${type.productType.sellPrice} Coins)",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            BuyButton(
                                label = "Beli (${type.price})",
                                enabled = farm.coins >= type.price && farm.animals.size < 8,
                                onClick = { onBuyAnimal(type) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("buy_animal_${type.id}")
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Hewan Ternak Anda",
                style = MaterialTheme.typography.titleSmall,
                color = InkDark,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(farm.animals, key = { it.id }) { animal ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ParchmentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DividerWarm, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(animal.type.accentHex)))
                            Text(
                                text = "${animal.type.displayName} • Lv.${animal.level}",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkDark
                            )
                        }
                        StockBadge(
                            label = "Produktivitas ${(animal.productivity * 100).toInt()}%",
                            positive = animal.hunger >= 40f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniMeter("Kesehatan", animal.health / 100f, MeadowGreen, Modifier.weight(1f))
                        MiniMeter("Kenyang", animal.hunger / 100f, SkyWater, Modifier.weight(1f))
                        MiniMeter(animal.type.productType.displayName, animal.productionProgress, HarvestGold, Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = { onFeedAnimal(animal.id) },
                            enabled = farm.coins >= WorldExpansionSystem.FEED_COST,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SkyWaterSoft,
                                contentColor = InkDark
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("feed_animal_${animal.id}")
                        ) {
                            Icon(Icons.Rounded.Restaurant, null, tint = SkyWater, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pakan (${WorldExpansionSystem.FEED_COST})", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onCollectAnimalProduct(animal.id) },
                            enabled = animal.isProductReady,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("collect_animal_${animal.id}")
                        ) {
                            Text("Ambil", style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = { onUpgradeAnimal(animal.id) },
                            enabled = animal.level < 5 && farm.coins >= animal.upgradeCost,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SproutTint, contentColor = InkDark),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upgrade_animal_${animal.id}")
                        ) {
                            Text(if (animal.level >= 5) "Maks" else "Lv+ (${animal.upgradeCost})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun VehiclesTab(
    farm: FarmSnapshot,
    onBuyVehicle: (VehicleType) -> Unit,
    onUpgradeVehicle: (VehicleType) -> Unit,
    onDriveVehicle: (VehicleType) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 260.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(VehicleType.entries) { type ->
            val owned = farm.vehicles.firstOrNull { it.type == type }
            HubCard(accentHex = type.accentHex) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(type.displayName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                        Text(type.roleLabel, style = MaterialTheme.typography.labelMedium, color = MeadowGreen)
                    }
                    if (owned != null) {
                        StockBadge("Lv.${owned.level}", positive = true)
                    } else {
                        StockBadge("${EconomySystem.formatCoins(type.price)} Coins", positive = farm.coins >= type.price)
                    }
                }
                Text(type.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)

                if (owned != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onDriveVehicle(type) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .testTag("drive_vehicle_${type.id}")
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kemudikan", style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = { onUpgradeVehicle(type) },
                            enabled = owned.level < 5 && farm.coins >= owned.upgradeCost,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SproutTint, contentColor = InkDark),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upgrade_vehicle_${type.id}")
                        ) {
                            Text(if (owned.level >= 5) "Maks" else "Lv+ (${owned.upgradeCost})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    BuyButton(
                        label = "Beli (${EconomySystem.formatCoins(type.price)})",
                        enabled = farm.coins >= type.price,
                        onClick = { onBuyVehicle(type) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buy_vehicle_${type.id}")
                    )
                }
            }
        }
    }
}

@Composable
internal fun WarehouseInventoryTab(
    farm: FarmSnapshot,
    onSellHarvest: (CropType, Int) -> Unit,
    onSellAnimalProduct: (AnimalProductType, Int) -> Unit
) {
    var category by remember { mutableStateOf(InventoryCategory.HARVEST) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InventoryCategory.entries.forEach { cat ->
                FilterChip(
                    selected = cat == category,
                    onClick = { category = cat },
                    label = { Text(cat.labelId, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HarvestGoldLight,
                        selectedLabelColor = InkDark
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("inv_cat_${cat.name.lowercase()}")
                )
            }
        }

        when (category) {
            InventoryCategory.SEEDS -> {
                val nonEmpty = CropType.entries.filter { (farm.seedStock[it] ?: 0) > 0 }
                if (nonEmpty.isEmpty()) {
                    EmptyWarehouseNotice("Stok benih kosong. Beli benih di tab Benih.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 190.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(nonEmpty) { crop ->
                            HubCard(accentHex = crop.accentHex) {
                                Text("Benih ${crop.displayName}", style = MaterialTheme.typography.titleSmall, color = InkDark)
                                Text("Stok: ${farm.seedStock[crop] ?: 0} kantong", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                        }
                    }
                }
            }
            InventoryCategory.HARVEST -> {
                val itemsList = CropType.entries.filter { (farm.harvestInventory[it] ?: 0) > 0 }
                if (itemsList.isEmpty()) {
                    EmptyWarehouseNotice("Gudang hasil panen masih kosong. Panen tanaman terlebih dahulu.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(itemsList) { crop ->
                            val qty = farm.harvestInventory[crop] ?: 0
                            SellRowCard(
                                title = crop.displayName,
                                subtitle = "Stok: $qty unit • Harga jual: ${crop.sellPrice} Coins/unit",
                                accentHex = crop.accentHex,
                                totalAllPrice = qty * crop.sellPrice,
                                onSellOne = { onSellHarvest(crop, 1) },
                                onSellAll = { onSellHarvest(crop, qty) },
                                testTagPrefix = "sell_harvest_${crop.id}"
                            )
                        }
                    }
                }
            }
            InventoryCategory.ANIMAL_PRODUCTS -> {
                val itemsList = AnimalProductType.entries.filter { (farm.animalProductInventory[it] ?: 0) > 0 }
                if (itemsList.isEmpty()) {
                    EmptyWarehouseNotice("Belum ada produk hewan/pabrik. Ambil hasil dari Hewan atau Bangunan.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(itemsList) { prod ->
                            val qty = farm.animalProductInventory[prod] ?: 0
                            SellRowCard(
                                title = prod.displayName,
                                subtitle = "Stok: $qty unit • Harga jual: ${prod.sellPrice} Coins/unit",
                                accentHex = prod.accentHex,
                                totalAllPrice = qty * prod.sellPrice,
                                onSellOne = { onSellAnimalProduct(prod, 1) },
                                onSellAll = { onSellAnimalProduct(prod, qty) },
                                testTagPrefix = "sell_product_${prod.id}"
                            )
                        }
                    }
                }
            }
            InventoryCategory.TOOLS -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(farm.ownedTools.toList()) { tool ->
                        HubCard(accentHex = tool.accentHex) {
                            Text(tool.displayName, style = MaterialTheme.typography.titleSmall, color = InkDark)
                            Text(tool.effectSummary, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TransactionHistoryTab(transactions: List<TransactionRecord>) {
    if (transactions.isEmpty()) {
        EmptyWarehouseNotice("Belum ada riwayat transaksi. Pembelian & penjualan akan tercatat otomatis di sini.")
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(transactions) { tx ->
            val isSell = tx.type == TransactionType.SELL
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ParchmentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DividerWarm, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSell) SproutTint else Color(0xFFFBE1D8)
                        ) {
                            Icon(
                                imageVector = if (isSell) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = tx.type.labelId,
                                tint = if (isSell) MeadowGreen else DangerRed,
                                modifier = Modifier.padding(6.dp).size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "${tx.type.labelId}: ${tx.quantity}× ${tx.itemName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkDark
                            )
                            Text(
                                text = "Hari ${tx.gameDay} • ${tx.gameTime} • Saldo akhir ${EconomySystem.formatCoins(tx.balanceAfter)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                    Text(
                        text = (if (tx.coinDelta >= 0) "+" else "") + EconomySystem.formatCoins(tx.coinDelta),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (tx.coinDelta >= 0) MeadowGreen else DangerRed
                    )
                }
            }
        }
    }
}

@Composable
private fun HubCard(accentHex: Long, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DividerWarm, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(accentHex))
            )
            content()
        }
    }
}

@Composable
private fun StockBadge(label: String, positive: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (positive) SproutTint else Color(0xFFFBE1D8)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = InkDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun BuyButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false
) {
    if (tonal) {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = HarvestGoldLight, contentColor = InkDark),
            modifier = modifier.height(48.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
            modifier = modifier.height(48.dp)
        ) {
            Icon(Icons.Rounded.AddShoppingCart, null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MiniMeter(label: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "$label ${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = InkMuted
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = color,
            trackColor = ParchmentMuted,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun SellRowCard(
    title: String,
    subtitle: String,
    accentHex: Long,
    totalAllPrice: Int,
    onSellOne: () -> Unit,
    onSellAll: () -> Unit,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ParchmentCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DividerWarm, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(Color(accentHex)))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = InkDark)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSellOne,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = HarvestGoldLight, contentColor = InkDark),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_1")
                ) {
                    Text("Jual 1", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onSellAll,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_all")
                ) {
                    Icon(Icons.Rounded.Sell, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Semua (+${EconomySystem.formatCoins(totalAllPrice)})", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun EmptyWarehouseNotice(message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = InkMuted, modifier = Modifier.size(36.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        }
    }
}
