package com.example.data.repository

import android.content.Context
import com.example.data.local.backup.BackupResult
import com.example.data.local.backup.LocalBackupManager
import com.example.data.local.backup.RestoreResult
import com.example.data.local.datastore.GameSettings
import com.example.data.local.datastore.GameSettingsDataStore
import com.example.data.local.datastore.GraphicsQuality
import com.example.data.local.db.AchievementEntity
import com.example.data.local.db.AnimalEntity
import com.example.data.local.db.AnimalProductStockEntity
import com.example.data.local.db.FarmDao
import com.example.data.local.db.FarmStateEntity
import com.example.data.local.db.FertilizerStockEntity
import com.example.data.local.db.HarvestInventoryEntity
import com.example.data.local.db.MissionEntity
import com.example.data.local.db.PlacedBuildingEntity
import com.example.data.local.db.PlotEntity
import com.example.data.local.db.SeedStockEntity
import com.example.data.local.db.ToolInventoryEntity
import com.example.data.local.db.TransactionRecordEntity
import com.example.data.local.db.VehicleEntity
import com.example.engine.world.WorldSceneRegistry
import com.example.gameplay.model.AchievementId
import com.example.gameplay.model.AchievementProgress
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.AnimalState
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.InventoryCategory
import com.example.gameplay.model.MissionId
import com.example.gameplay.model.MissionProgress
import com.example.gameplay.model.PlacedBuilding
import com.example.gameplay.model.PlayerStats
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.TransactionRecord
import com.example.gameplay.model.TransactionType
import com.example.gameplay.model.VehicleState
import com.example.gameplay.model.VehicleType
import com.example.gameplay.model.WorldExpansionRegistry
import com.example.gameplay.system.EconomySystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

private data class CoreBundle(
    val state: FarmStateEntity?,
    val plots: List<PlotEntity>,
    val seeds: List<SeedStockEntity>,
    val harvests: List<HarvestInventoryEntity>
)

private data class EconBundle(
    val fertilizers: List<FertilizerStockEntity>,
    val animalProducts: List<AnimalProductStockEntity>,
    val tools: List<ToolInventoryEntity>,
    val transactions: List<TransactionRecordEntity>
)

private data class WorldBundle(
    val animals: List<AnimalEntity>,
    val buildings: List<PlacedBuildingEntity>,
    val vehicles: List<VehicleEntity>,
    val missions: List<MissionEntity>,
    val achievements: List<AchievementEntity>
)

class FarmRepository(
    private val farmDao: FarmDao,
    private val settingsStore: GameSettingsDataStore,
    private val backupDir: File? = null
) {
    val settingsFlow: Flow<GameSettings> = settingsStore.settingsFlow

    private val coreFlow = combine(
        farmDao.observeFarmState(),
        farmDao.observePlots(),
        farmDao.observeSeedStock(),
        farmDao.observeHarvestInventory()
    ) { s, p, se, h -> CoreBundle(s, p, se, h) }

    private val econFlow = combine(
        farmDao.observeFertilizerStock(),
        farmDao.observeAnimalProductStock(),
        farmDao.observeToolInventory(),
        farmDao.observeTransactions()
    ) { f, ap, t, tx -> EconBundle(f, ap, t, tx) }

    private val worldFlow = combine(
        farmDao.observeAnimals(),
        farmDao.observeBuildings(),
        farmDao.observeVehicles(),
        farmDao.observeMissions(),
        farmDao.observeAchievements()
    ) { an, b, v, m, ac -> WorldBundle(an, b, v, m, ac) }

    val farmSnapshotFlow: Flow<FarmSnapshot> = combine(coreFlow, econFlow, worldFlow) { core, econ, world ->
        val state = core.state
        if (state == null || core.plots.isEmpty()) {
            createStarterSnapshot()
        } else {
            val seedMap = CropType.entries.associateWith { c -> core.seeds.firstOrNull { it.cropId == c.id }?.quantity ?: 0 }
            val harvMap = CropType.entries.associateWith { c -> core.harvests.firstOrNull { it.cropId == c.id }?.quantity ?: 0 }
            val fertMap = FertilizerType.entries.associateWith { ft -> econ.fertilizers.firstOrNull { it.fertilizerId == ft.id }?.quantity ?: 0 }
            val prodMap = AnimalProductType.entries.associateWith { ap -> econ.animalProducts.firstOrNull { it.productId == ap.id }?.quantity ?: 0 }
            val tools = buildSet {
                add(ToolItemType.WOODEN_HOE)
                econ.tools.filter { it.owned }.forEach { ToolItemType.fromId(it.toolId)?.let { add(it) } }
            }
            val animals = world.animals.mapNotNull { e ->
                AnimalType.fromId(e.typeId)?.let { t ->
                    AnimalState(e.id, t, e.level, e.health, e.hunger, e.productionProgress, e.homeX, e.homeZ)
                }
            }
            val buildings = world.buildings.mapNotNull { e ->
                BuildingType.fromId(e.typeId)?.let { t ->
                    PlacedBuilding(e.id, t, e.slotId, e.worldX, e.worldZ, e.level, e.productionProgress)
                }
            }.ifEmpty { WorldExpansionRegistry.starterBuildings }
            val vehicles = world.vehicles.mapNotNull { e ->
                VehicleType.fromId(e.typeId)?.let { t ->
                    VehicleState(t, e.level, e.worldX, e.worldZ, e.headingDegY)
                }
            }
            val missions = MissionId.entries.map { id ->
                val e = world.missions.firstOrNull { it.missionName == id.name }
                MissionProgress(id, e?.progress ?: 0, e?.claimed ?: false)
            }
            val achievements = AchievementId.entries.map { id ->
                val e = world.achievements.firstOrNull { it.achievementName == id.name }
                AchievementProgress(id, e?.progress ?: 0, e?.claimed ?: false)
            }
            FarmSnapshot(
                coins = state.coins,
                day = state.day,
                gameMinutesOfDay = state.gameMinutesOfDay,
                totalHarvested = state.totalHarvested,
                plots = core.plots.sortedBy { it.plotId }.map { it.toDomain() },
                seedStock = seedMap,
                fertilizerStock = fertMap,
                harvestInventory = harvMap,
                animalProductInventory = prodMap,
                ownedTools = tools,
                transactions = econ.transactions.map { it.toDomain() },
                animals = animals,
                buildings = buildings,
                vehicles = vehicles,
                activeVehicleType = VehicleType.fromId(state.activeVehicleId),
                missions = missions,
                achievements = achievements,
                stats = PlayerStats(
                    level = state.playerLevel,
                    xp = state.playerXp,
                    totalPlowed = state.totalPlowed,
                    totalPlanted = state.totalPlanted,
                    totalWatered = state.totalWatered,
                    totalHarvested = state.totalHarvested,
                    totalEarnedCoins = state.totalEarnedCoins,
                    totalAnimalFed = state.totalAnimalFed,
                    totalProductsCollected = state.totalProductsCollected,
                    tutorialCompleted = state.tutorialCompleted,
                    tutorialStep = state.tutorialStep
                )
            )
        }
    }

    suspend fun hasSavedGame(): Boolean = withContext(Dispatchers.IO) {
        farmDao.getFarmStateOnce() != null
    }

    suspend fun ensureInitialized() {
        if (farmDao.getFarmStateOnce() == null) {
            saveSnapshot(createStarterSnapshot())
        }
    }

    suspend fun loadGame(): FarmSnapshot {
        ensureInitialized()
        return farmSnapshotFlow.first()
    }

    suspend fun startNewGame(): FarmSnapshot {
        val fresh = createStarterSnapshot()
        farmDao.wipeAllForNewGame()
        saveSnapshot(fresh)
        return fresh
    }

    suspend fun saveSnapshot(snapshot: FarmSnapshot) = withContext(Dispatchers.IO) {
        farmDao.saveFullSnapshot(
            state = snapshot.toStateEntity(),
            plots = snapshot.plots.map { it.toEntity() },
            seeds = CropType.entries.map { SeedStockEntity(it.id, snapshot.seedStock[it] ?: 0) },
            harvests = CropType.entries.map { HarvestInventoryEntity(it.id, snapshot.harvestInventory[it] ?: 0) },
            fertilizers = FertilizerType.entries.map { FertilizerStockEntity(it.id, snapshot.fertilizerStock[it] ?: 0) },
            animalProducts = AnimalProductType.entries.map { AnimalProductStockEntity(it.id, snapshot.animalProductInventory[it] ?: 0) },
            tools = ToolItemType.entries.map { ToolInventoryEntity(it.id, snapshot.ownedTools.contains(it)) },
            animals = snapshot.animals.map { it.toEntity() },
            buildings = snapshot.buildings.map { it.toEntity() },
            vehicles = snapshot.vehicles.map { it.toEntity() },
            missions = snapshot.missions.map { MissionEntity(it.mission.name, it.progress, it.claimed) },
            achievements = snapshot.achievements.map { AchievementEntity(it.achievement.name, it.progress, it.claimed) }
        )
    }

    suspend fun saveSnapshotWithTransaction(snapshot: FarmSnapshot, tx: TransactionRecord): Long = withContext(Dispatchers.IO) {
        farmDao.saveSnapshotAndTransaction(
            state = snapshot.toStateEntity(),
            plots = snapshot.plots.map { it.toEntity() },
            seeds = CropType.entries.map { SeedStockEntity(it.id, snapshot.seedStock[it] ?: 0) },
            harvests = CropType.entries.map { HarvestInventoryEntity(it.id, snapshot.harvestInventory[it] ?: 0) },
            fertilizers = FertilizerType.entries.map { FertilizerStockEntity(it.id, snapshot.fertilizerStock[it] ?: 0) },
            animalProducts = AnimalProductType.entries.map { AnimalProductStockEntity(it.id, snapshot.animalProductInventory[it] ?: 0) },
            tools = ToolItemType.entries.map { ToolInventoryEntity(it.id, snapshot.ownedTools.contains(it)) },
            animals = snapshot.animals.map { it.toEntity() },
            buildings = snapshot.buildings.map { it.toEntity() },
            vehicles = snapshot.vehicles.map { it.toEntity() },
            missions = snapshot.missions.map { MissionEntity(it.mission.name, it.progress, it.claimed) },
            achievements = snapshot.achievements.map { AchievementEntity(it.achievement.name, it.progress, it.claimed) },
            tx = tx.toEntity()
        )
    }

    suspend fun backupLocally(snapshot: FarmSnapshot): BackupResult = withContext(Dispatchers.IO) {
        val dir = backupDir ?: return@withContext BackupResult.Error("Direktori backup tidak tersedia.")
        LocalBackupManager.writeBackupAtomic(dir, snapshot)
    }

    suspend fun restoreLocalBackup(): RestoreResult = withContext(Dispatchers.IO) {
        val dir = backupDir ?: return@withContext RestoreResult.Missing
        val res = LocalBackupManager.readBackup(dir)
        if (res is RestoreResult.Restored) {
            saveSnapshot(res.snapshot)
        }
        res
    }

    suspend fun updateQuality(q: GraphicsQuality) = settingsStore.updateQuality(q)
    suspend fun updateTargetFps(fps: Int) = settingsStore.updateTargetFps(fps)
    suspend fun updateShadowsEnabled(enabled: Boolean) = settingsStore.updateShadowsEnabled(enabled)
    suspend fun updateSoundEnabled(enabled: Boolean) = settingsStore.updateSoundEnabled(enabled)
    suspend fun updateMusicEnabled(enabled: Boolean) = settingsStore.updateMusicEnabled(enabled)
    suspend fun updatePanSensitivity(value: Float) = settingsStore.updatePanSensitivity(value)
    suspend fun updateShowGridDebug(enabled: Boolean) = settingsStore.updateShowGridDebug(enabled)

    companion object {
        fun createStarterSnapshot(): FarmSnapshot {
            val plotSpecs = WorldSceneRegistry.worldObjects.filter { it.plotId != null }
            val plots = plotSpecs.mapIndexed { idx, spec ->
                val pId = spec.plotId!!
                when (idx) {
                    0 -> PlotState(pId, spec.displayName, spec.gridCoord.x, spec.gridCoord.z, PlotStatus.EMPTY)
                    1 -> PlotState(pId, spec.displayName, spec.gridCoord.x, spec.gridCoord.z, PlotStatus.PLOWED, moisture = 0.25f)
                    2 -> PlotState(pId, spec.displayName, spec.gridCoord.x, spec.gridCoord.z, PlotStatus.PLANTED, CropType.PADI, growthProgress = 0.14f, moisture = 0.85f, wateredCount = 1)
                    3 -> PlotState(pId, spec.displayName, spec.gridCoord.x, spec.gridCoord.z, PlotStatus.GROWING, CropType.WORTEL, growthProgress = 0.62f, moisture = 0.72f, wateredCount = 2)
                    4 -> PlotState(pId, spec.displayName, spec.gridCoord.x, spec.gridCoord.z, PlotStatus.READY_TO_HARVEST, CropType.TOMAT, growthProgress = 1.0f, moisture = 0.55f, wateredCount = 2, fertilized = true, yieldBonus = 1)
                    else -> PlotState(pId, spec.displayName, spec.gridCoord.x, spec.gridCoord.z, PlotStatus.EMPTY)
                }
            }
            val starterSeeds = mapOf(
                CropType.PADI to 3,
                CropType.JAGUNG to 2,
                CropType.GANDUM to 4,
                CropType.TOMAT to 2,
                CropType.WORTEL to 2,
                CropType.KENTANG to 2,
                CropType.CABAI to 1,
                CropType.TERONG to 1,
                CropType.STROBERI to 1
            )
            val starterFertilizers = mapOf(
                FertilizerType.BASIC to 4,
                FertilizerType.ORGANIC to 2,
                FertilizerType.SUPER to 0
            )
            // Starter chicken & cow so the 3D farm immediately feels alive with idle/walking animals
            val starterAnimals = listOf(
                AnimalState("animal_chicken_starter", AnimalType.CHICKEN, level = 1, health = 100f, hunger = 90f, productionProgress = 0.6f, homeX = -1.6f, homeZ = 5.0f),
                AnimalState("animal_cow_starter", AnimalType.COW, level = 1, health = 100f, hunger = 88f, productionProgress = 0.45f, homeX = -0.3f, homeZ = 5.0f)
            )
            return FarmSnapshot(
                coins = EconomySystem.STARTING_COINS,
                day = 1,
                gameMinutesOfDay = 480f,
                totalHarvested = 0,
                plots = plots,
                seedStock = starterSeeds,
                fertilizerStock = starterFertilizers,
                harvestInventory = CropType.entries.associateWith { 0 },
                animalProductInventory = AnimalProductType.entries.associateWith { 0 },
                ownedTools = setOf(ToolItemType.WOODEN_HOE),
                transactions = emptyList(),
                animals = starterAnimals,
                buildings = WorldExpansionRegistry.starterBuildings,
                vehicles = emptyList(),
                activeVehicleType = null,
                missions = MissionId.entries.map { MissionProgress(it) },
                achievements = AchievementId.entries.map { AchievementProgress(it) },
                stats = PlayerStats()
            )
        }
    }
}

private fun FarmSnapshot.toStateEntity() = FarmStateEntity(
    id = 1,
    coins = coins,
    day = day,
    gameMinutesOfDay = gameMinutesOfDay,
    fertilizerCount = fertilizerCount,
    totalHarvested = totalHarvested,
    updatedAtEpochMs = System.currentTimeMillis(),
    playerLevel = stats.level,
    playerXp = stats.xp,
    totalPlowed = stats.totalPlowed,
    totalPlanted = stats.totalPlanted,
    totalWatered = stats.totalWatered,
    totalEarnedCoins = stats.totalEarnedCoins,
    totalAnimalFed = stats.totalAnimalFed,
    totalProductsCollected = stats.totalProductsCollected,
    tutorialCompleted = stats.tutorialCompleted,
    tutorialStep = stats.tutorialStep,
    activeVehicleId = activeVehicleType?.id
)

private fun PlotEntity.toDomain() = PlotState(
    plotId = plotId, label = label, gridX = gridX, gridZ = gridZ,
    status = PlotStatus.entries.firstOrNull { it.name == statusName } ?: PlotStatus.EMPTY,
    cropType = CropType.fromId(cropId), growthProgress = growthProgress,
    moisture = moisture, wateredCount = wateredCount, fertilized = fertilized, yieldBonus = yieldBonus
)

private fun PlotState.toEntity() = PlotEntity(
    plotId = plotId, label = label, gridX = gridX, gridZ = gridZ,
    statusName = status.name, cropId = cropType?.id, growthProgress = growthProgress,
    moisture = moisture, wateredCount = wateredCount, fertilized = fertilized, yieldBonus = yieldBonus
)

private fun AnimalState.toEntity() = AnimalEntity(id, type.id, level, health, hunger, productionProgress, homeX, homeZ)
private fun PlacedBuilding.toEntity() = PlacedBuildingEntity(id, type.id, slotId, worldX, worldZ, level, productionProgress)
private fun VehicleState.toEntity() = VehicleEntity(type.id, level, worldX, worldZ, headingDegY)

private fun TransactionRecordEntity.toDomain() = TransactionRecord(
    id = id,
    type = TransactionType.entries.firstOrNull { it.name == typeName } ?: TransactionType.BUY,
    category = InventoryCategory.entries.firstOrNull { it.name == categoryName } ?: InventoryCategory.SEEDS,
    itemName = itemName, quantity = quantity, unitPrice = unitPrice,
    coinDelta = coinDelta, balanceAfter = balanceAfter, gameDay = gameDay,
    gameTime = gameTime, createdAtEpochMs = createdAtEpochMs
)

private fun TransactionRecord.toEntity() = TransactionRecordEntity(
    typeName = type.name, categoryName = category.name, itemName = itemName,
    quantity = quantity, unitPrice = unitPrice, coinDelta = coinDelta,
    balanceAfter = balanceAfter, gameDay = gameDay, gameTime = gameTime, createdAtEpochMs = createdAtEpochMs
)
