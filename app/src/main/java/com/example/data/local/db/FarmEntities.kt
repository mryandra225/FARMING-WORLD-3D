package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "farm_state")
data class FarmStateEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 5_000,
    val day: Int = 1,
    val gameMinutesOfDay: Float = 480f,
    val fertilizerCount: Int = 6,
    val totalHarvested: Int = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val playerLevel: Int = 1,
    val playerXp: Int = 0,
    val totalPlowed: Int = 0,
    val totalPlanted: Int = 0,
    val totalWatered: Int = 0,
    val totalEarnedCoins: Int = 0,
    val totalAnimalFed: Int = 0,
    val totalProductsCollected: Int = 0,
    val tutorialCompleted: Boolean = false,
    val tutorialStep: Int = 0,
    val activeVehicleId: String? = null
)

@Entity(tableName = "farm_plots")
data class PlotEntity(
    @PrimaryKey val plotId: String,
    val label: String,
    val gridX: Int,
    val gridZ: Int,
    val statusName: String,
    val cropId: String?,
    val growthProgress: Float,
    val moisture: Float,
    val wateredCount: Int,
    val fertilized: Boolean,
    val yieldBonus: Int = 0
)

@Entity(tableName = "seed_stock")
data class SeedStockEntity(
    @PrimaryKey val cropId: String,
    val quantity: Int
)

@Entity(tableName = "harvest_inventory")
data class HarvestInventoryEntity(
    @PrimaryKey val cropId: String,
    val quantity: Int
)

@Entity(tableName = "fertilizer_stock")
data class FertilizerStockEntity(
    @PrimaryKey val fertilizerId: String,
    val quantity: Int
)

@Entity(tableName = "animal_product_stock")
data class AnimalProductStockEntity(
    @PrimaryKey val productId: String,
    val quantity: Int
)

@Entity(tableName = "tool_inventory")
data class ToolInventoryEntity(
    @PrimaryKey val toolId: String,
    val owned: Boolean
)

@Entity(tableName = "transaction_history")
data class TransactionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val typeName: String,
    val categoryName: String,
    val itemName: String,
    val quantity: Int,
    val unitPrice: Int,
    val coinDelta: Int,
    val balanceAfter: Int,
    val gameDay: Int,
    val gameTime: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "farm_animals")
data class AnimalEntity(
    @PrimaryKey val id: String,
    val typeId: String,
    val level: Int,
    val health: Float,
    val hunger: Float,
    val productionProgress: Float,
    val homeX: Float,
    val homeZ: Float
)

@Entity(tableName = "placed_buildings")
data class PlacedBuildingEntity(
    @PrimaryKey val id: String,
    val typeId: String,
    val slotId: String,
    val worldX: Float,
    val worldZ: Float,
    val level: Int,
    val productionProgress: Float
)

@Entity(tableName = "owned_vehicles")
data class VehicleEntity(
    @PrimaryKey val typeId: String,
    val level: Int,
    val worldX: Float,
    val worldZ: Float,
    val headingDegY: Float
)

@Entity(tableName = "mission_progress")
data class MissionEntity(
    @PrimaryKey val missionName: String,
    val progress: Int,
    val claimed: Boolean
)

@Entity(tableName = "achievement_progress")
data class AchievementEntity(
    @PrimaryKey val achievementName: String,
    val progress: Int,
    val claimed: Boolean
)
