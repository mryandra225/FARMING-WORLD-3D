package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmDao {
    @Query("SELECT * FROM farm_state WHERE id = 1")
    fun observeFarmState(): Flow<FarmStateEntity?>

    @Query("SELECT * FROM farm_plots ORDER BY plotId ASC")
    fun observePlots(): Flow<List<PlotEntity>>

    @Query("SELECT * FROM seed_stock")
    fun observeSeedStock(): Flow<List<SeedStockEntity>>

    @Query("SELECT * FROM harvest_inventory")
    fun observeHarvestInventory(): Flow<List<HarvestInventoryEntity>>

    @Query("SELECT * FROM fertilizer_stock")
    fun observeFertilizerStock(): Flow<List<FertilizerStockEntity>>

    @Query("SELECT * FROM animal_product_stock")
    fun observeAnimalProductStock(): Flow<List<AnimalProductStockEntity>>

    @Query("SELECT * FROM tool_inventory")
    fun observeToolInventory(): Flow<List<ToolInventoryEntity>>

    @Query("SELECT * FROM transaction_history ORDER BY id DESC LIMIT 120")
    fun observeTransactions(): Flow<List<TransactionRecordEntity>>

    @Query("SELECT * FROM farm_animals")
    fun observeAnimals(): Flow<List<AnimalEntity>>

    @Query("SELECT * FROM placed_buildings")
    fun observeBuildings(): Flow<List<PlacedBuildingEntity>>

    @Query("SELECT * FROM owned_vehicles")
    fun observeVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM mission_progress")
    fun observeMissions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM achievement_progress")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM farm_state WHERE id = 1")
    suspend fun getFarmStateOnce(): FarmStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFarmState(entity: FarmStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlots(plots: List<PlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeeds(seeds: List<SeedStockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHarvests(harvests: List<HarvestInventoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFertilizers(items: List<FertilizerStockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnimalProducts(items: List<AnimalProductStockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTools(items: List<ToolInventoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnimals(items: List<AnimalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBuildings(items: List<PlacedBuildingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicles(items: List<VehicleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissions(items: List<MissionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    @Insert
    suspend fun insertTransaction(record: TransactionRecordEntity): Long

    @Query("DELETE FROM farm_animals")
    suspend fun clearAnimals()

    @Query("DELETE FROM placed_buildings")
    suspend fun clearBuildings()

    @Query("DELETE FROM owned_vehicles")
    suspend fun clearVehicles()

    @Query("DELETE FROM transaction_history")
    suspend fun clearTransactions()

    @Query("DELETE FROM mission_progress")
    suspend fun clearMissions()

    @Query("DELETE FROM achievement_progress")
    suspend fun clearAchievements()

    @Query("DELETE FROM farm_state")
    suspend fun clearFarmState()

    @Query("DELETE FROM farm_plots")
    suspend fun clearPlots()

    @Transaction
    suspend fun saveFullSnapshot(
        state: FarmStateEntity,
        plots: List<PlotEntity>,
        seeds: List<SeedStockEntity>,
        harvests: List<HarvestInventoryEntity>,
        fertilizers: List<FertilizerStockEntity>,
        animalProducts: List<AnimalProductStockEntity>,
        tools: List<ToolInventoryEntity>,
        animals: List<AnimalEntity>,
        buildings: List<PlacedBuildingEntity>,
        vehicles: List<VehicleEntity>,
        missions: List<MissionEntity>,
        achievements: List<AchievementEntity>
    ) {
        upsertFarmState(state)
        upsertPlots(plots)
        upsertSeeds(seeds)
        upsertHarvests(harvests)
        upsertFertilizers(fertilizers)
        upsertAnimalProducts(animalProducts)
        upsertTools(tools)
        clearAnimals()
        if (animals.isNotEmpty()) upsertAnimals(animals)
        clearBuildings()
        if (buildings.isNotEmpty()) upsertBuildings(buildings)
        clearVehicles()
        if (vehicles.isNotEmpty()) upsertVehicles(vehicles)
        upsertMissions(missions)
        upsertAchievements(achievements)
    }

    @Transaction
    suspend fun saveSnapshotAndTransaction(
        state: FarmStateEntity,
        plots: List<PlotEntity>,
        seeds: List<SeedStockEntity>,
        harvests: List<HarvestInventoryEntity>,
        fertilizers: List<FertilizerStockEntity>,
        animalProducts: List<AnimalProductStockEntity>,
        tools: List<ToolInventoryEntity>,
        animals: List<AnimalEntity>,
        buildings: List<PlacedBuildingEntity>,
        vehicles: List<VehicleEntity>,
        missions: List<MissionEntity>,
        achievements: List<AchievementEntity>,
        tx: TransactionRecordEntity
    ): Long {
        saveFullSnapshot(
            state, plots, seeds, harvests, fertilizers, animalProducts, tools,
            animals, buildings, vehicles, missions, achievements
        )
        return insertTransaction(tx)
    }

    @Transaction
    suspend fun wipeAllForNewGame() {
        clearFarmState()
        clearPlots()
        clearAnimals()
        clearBuildings()
        clearVehicles()
        clearTransactions()
        clearMissions()
        clearAchievements()
    }
}
