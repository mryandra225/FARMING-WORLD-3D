package com.example

import com.example.data.local.backup.BackupResult
import com.example.data.local.backup.LocalBackupManager
import com.example.data.local.backup.RestoreResult
import com.example.data.repository.FarmRepository
import com.example.gameplay.model.AchievementId
import com.example.gameplay.model.ActionFeedback
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.MissionId
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.VehicleType
import com.example.gameplay.system.EconomySystem
import com.example.gameplay.system.WorldExpansionSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FarmingWorldFullTest {

    @Test
    fun economyValidatesStartingBalanceOverdraftOversellAndToolDuplicates() {
        var state = FarmRepository.createStarterSnapshot()
        assertEquals(5_000, state.coins)

        // Buy seeds & check balance + transaction record
        val seedOut = EconomySystem.buySeed(state, CropType.PADI, 4)
        assertTrue(seedOut.feedback is ActionFeedback.Success)
        assertEquals(5_000 - CropType.PADI.seedPrice * 4, seedOut.snapshot.coins)
        assertNotNull(seedOut.newTransaction)
        assertEquals(1, seedOut.snapshot.transactions.size)
        state = seedOut.snapshot

        // Overdraft rejected
        val brokeOut = EconomySystem.buySeed(state.copy(coins = 10), CropType.STROBERI, 1)
        assertTrue(brokeOut.feedback is ActionFeedback.Error)
        assertEquals(10, brokeOut.snapshot.coins)

        // Oversell rejected
        val oversellHarvest = EconomySystem.sellHarvest(state, CropType.TOMAT, 1)
        assertTrue(oversellHarvest.feedback is ActionFeedback.Error)
        val oversellProd = EconomySystem.sellAnimalProduct(state, AnimalProductType.MILK, 1)
        assertTrue(oversellProd.feedback is ActionFeedback.Error)

        // Buy permanent tool once; duplicate purchase is ignored without charging
        val toolOut1 = EconomySystem.buyTool(state, ToolItemType.GOLDEN_SICKLE)
        assertTrue(toolOut1.feedback is ActionFeedback.Success)
        val balAfterTool = toolOut1.snapshot.coins
        val toolOut2 = EconomySystem.buyTool(toolOut1.snapshot, ToolItemType.GOLDEN_SICKLE)
        assertTrue(toolOut2.feedback is ActionFeedback.Info)
        assertEquals(balAfterTool, toolOut2.snapshot.coins)

        // Buy fertilizer & verify stock
        val fertOut = EconomySystem.buyFertilizer(toolOut2.snapshot, FertilizerType.SUPER, 2)
        assertTrue(fertOut.feedback is ActionFeedback.Success)
        assertEquals(2, fertOut.snapshot.fertilizerStock[FertilizerType.SUPER])
    }

    @Test
    fun animalLifecycleSupportsPurchaseFeedUpgradeAndCollection() {
        var state = FarmRepository.createStarterSnapshot()
        val beforeCount = state.animals.size

        // Buy sheep
        val buyOut = WorldExpansionSystem.buyAnimal(state, AnimalType.SHEEP)
        assertTrue(buyOut.feedback is ActionFeedback.Success)
        state = buyOut.snapshot
        assertEquals(beforeCount + 1, state.animals.size)
        val sheep = state.animals.last()

        // Feed logs transaction & restores hunger
        val coinsBeforeFeed = state.coins
        val txBeforeFeed = state.transactions.size
        val feedOut = WorldExpansionSystem.feedAnimal(state, sheep.id)
        assertTrue(feedOut.feedback is ActionFeedback.Success)
        state = feedOut.snapshot
        assertEquals(coinsBeforeFeed - WorldExpansionSystem.FEED_COST, state.coins)
        assertEquals(txBeforeFeed + 1, state.transactions.size)
        assertEquals(100f, state.animals.first { it.id == sheep.id }.hunger, 0.01f)

        // Upgrade increases level & productivity
        val upOut = WorldExpansionSystem.upgradeAnimal(state, sheep.id)
        assertTrue(upOut.feedback is ActionFeedback.Success)
        state = upOut.snapshot
        assertEquals(2, state.animals.first { it.id == sheep.id }.level)

        // Advance world clock until wool is ready, then collect
        repeat(6) {
            state = WorldExpansionSystem.tickWorldSystems(state, 10f)
        }
        val readySheep = state.animals.first { it.id == sheep.id }
        assertTrue(readySheep.isProductReady)
        val colOut = WorldExpansionSystem.collectAnimalProduct(state, sheep.id)
        assertTrue(colOut.feedback is ActionFeedback.Success)
        assertTrue((colOut.snapshot.animalProductInventory[AnimalProductType.WOOL] ?: 0) >= 1)
    }

    @Test
    fun buildingPlacementPreventsOverlapAndRunsProductionAndGreenhouseBonus() {
        var state = FarmRepository.createStarterSnapshot()

        // Place Chicken Coop in open slot
        val place1 = WorldExpansionSystem.buyAndPlaceBuilding(state, BuildingType.CHICKEN_COOP, "slot_north_e")
        assertTrue(place1.feedback is ActionFeedback.Success)
        state = place1.snapshot
        assertFalse(WorldExpansionSystem.canPlaceBuildingAt(state, "slot_north_e"))

        // Reject overlapping placement on same slot
        val overlap = WorldExpansionSystem.buyAndPlaceBuilding(state, BuildingType.GRANARY, "slot_north_e")
        assertTrue(overlap.feedback is ActionFeedback.Error)

        // Place Greenhouse & verify Greenhouse boosts crop growth before maturity
        val gh = WorldExpansionSystem.buyAndPlaceBuilding(state, BuildingType.GREENHOUSE, "slot_west_n")
        assertTrue(gh.feedback is ActionFeedback.Success)
        state = gh.snapshot
        val withGh = WorldExpansionSystem.tickWorldSystems(state, 5f)
        val withoutGh = WorldExpansionSystem.tickWorldSystems(
            state.copy(buildings = state.buildings.filterNot { it.type == BuildingType.GREENHOUSE }),
            5f
        )
        val pWith = withGh.plots.first { it.plotId == "plot_2" }.growthProgress
        val pWithout = withoutGh.plots.first { it.plotId == "plot_2" }.growthProgress
        assertTrue(pWith > pWithout)

        // Upgrade Coop & tick world -> Coop produces Egg
        val coop = state.buildings.first { it.type == BuildingType.CHICKEN_COOP }
        val up = WorldExpansionSystem.upgradeBuilding(state, coop.id)
        assertTrue(up.feedback is ActionFeedback.Success)
        state = up.snapshot

        repeat(4) {
            state = WorldExpansionSystem.tickWorldSystems(state, 10f)
        }
        val readyCoop = state.buildings.first { it.type == BuildingType.CHICKEN_COOP }
        assertTrue(readyCoop.isProductReady)
        val col = WorldExpansionSystem.collectBuildingProduct(state, readyCoop.id)
        assertTrue(col.feedback is ActionFeedback.Success)
        assertTrue((col.snapshot.animalProductInventory[AnimalProductType.EGG] ?: 0) >= 1)
    }

    @Test
    fun vehiclesAvoidCollisionsAndExecuteRealFarmingTasks() {
        var state = FarmRepository.createStarterSnapshot()

        // Buy tractor & test river boundary clamp
        state = WorldExpansionSystem.buyVehicle(state, VehicleType.TRACTOR).snapshot
        repeat(40) {
            state = WorldExpansionSystem.driveActiveVehicle(state, 1f, 0f)
        }
        val tractor = state.vehicles.first { it.type == VehicleType.TRACTOR }
        assertTrue(tractor.worldX <= 3.31f)

        // Execute tractor task -> plows all EMPTY plots
        val plowRes = WorldExpansionSystem.executeVehicleTask(state, CropType.PADI)
        assertTrue(plowRes.feedback is ActionFeedback.Success)
        state = plowRes.snapshot
        assertTrue(state.plots.none { it.status == PlotStatus.EMPTY })

        // Buy cargo truck, seed harvest inventory, and verify +15% export bonus
        state = WorldExpansionSystem.buyVehicle(state, VehicleType.CARGO_TRUCK).snapshot
        state = state.copy(harvestInventory = mapOf(CropType.PADI to 10))
        val coinsBefore = state.coins
        val expectedGross = CropType.PADI.sellPrice * 10
        val truckRes = WorldExpansionSystem.executeVehicleTask(state, CropType.PADI)
        assertTrue(truckRes.feedback is ActionFeedback.Success)
        assertEquals(coinsBefore + (expectedGross * 1.15f).toInt(), truckRes.snapshot.coins)
        assertEquals(0, truckRes.snapshot.harvestInventory[CropType.PADI])
    }

    @Test
    fun missionsAchievementsAndXpLevelUpWork() {
        var state = FarmRepository.createStarterSnapshot()
        // Complete PLOW_3 mission
        state = WorldExpansionSystem.incrementMission(state, MissionId.PLOW_3, 3)
        val coinsBefore = state.coins
        val claimM = WorldExpansionSystem.claimMission(state, MissionId.PLOW_3)
        assertTrue(claimM.feedback is ActionFeedback.Success)
        assertEquals(coinsBefore + MissionId.PLOW_3.rewardCoins, claimM.snapshot.coins)

        // XP level up
        val leveled = WorldExpansionSystem.grantXp(claimM.snapshot.stats, 500)
        assertTrue(leveled.level >= 2)

        // Sync & claim achievement FIRST_HARVEST
        val readyAch = WorldExpansionSystem.syncProgress(claimM.snapshot.copy(totalHarvested = 6))
        val claimA = WorldExpansionSystem.claimAchievement(readyAch, AchievementId.FIRST_HARVEST)
        assertTrue(claimA.feedback is ActionFeedback.Success)
        assertTrue(claimA.snapshot.achievements.first { it.achievement == AchievementId.FIRST_HARVEST }.claimed)
    }

    @Test
    fun localBackupRoundtripsLargeGameStateAndDetectsCorruption() {
        var state = FarmRepository.createStarterSnapshot()
        // Build a large rich farm state across all tables
        state = EconomySystem.buyTool(state, ToolItemType.IRON_HOE).snapshot
        state = EconomySystem.buySeed(state, CropType.STROBERI, 12).snapshot
        state = EconomySystem.buyFertilizer(state, FertilizerType.ORGANIC, 5).snapshot
        state = WorldExpansionSystem.buyAnimal(state, AnimalType.SHEEP).snapshot
        state = WorldExpansionSystem.buyAnimal(state, AnimalType.GOAT).snapshot
        state = WorldExpansionSystem.buyAndPlaceBuilding(state, BuildingType.GRANARY, "slot_south_w").snapshot
        state = WorldExpansionSystem.buyAndPlaceBuilding(state, BuildingType.GREENHOUSE, "slot_north_e").snapshot
        state = WorldExpansionSystem.buyVehicle(state, VehicleType.TRACTOR).snapshot
        state = state.copy(
            day = 9,
            totalHarvested = 42,
            harvestInventory = CropType.entries.associateWith { it.ordinal + 2 },
            animalProductInventory = AnimalProductType.entries.associateWith { it.ordinal + 1 },
            stats = state.stats.copy(level = 4, xp = 85, tutorialCompleted = true)
        )

        val dir = createTempDirectory("fw3d_backup_test").toFile()
        try {
            val writeRes = LocalBackupManager.writeBackupAtomic(dir, state)
            assertTrue(writeRes is BackupResult.Success)

            val readRes = LocalBackupManager.readBackup(dir)
            assertTrue(readRes is RestoreResult.Restored)
            val restored = (readRes as RestoreResult.Restored).snapshot
            assertEquals(state.coins, restored.coins)
            assertEquals(state.day, restored.day)
            assertEquals(state.animals.size, restored.animals.size)
            assertEquals(state.buildings.size, restored.buildings.size)
            assertEquals(state.vehicles.size, restored.vehicles.size)
            assertEquals(state.stats.level, restored.stats.level)
            assertEquals(state.harvestInventory[CropType.STROBERI], restored.harvestInventory[CropType.STROBERI])
            assertTrue(restored.ownedTools.contains(ToolItemType.IRON_HOE))

            // Tamper with payload inside wrapper JSON -> SHA-256 checksum must reject as Corrupted
            val backupFile = File(dir, LocalBackupManager.BACKUP_FILENAME)
            val originalText = backupFile.readText(Charsets.UTF_8)
            val tampered = originalText.replace("\\\"day\\\":9", "\\\"day\\\":999")
            assertTrue("Tampered payload must differ from original", tampered != originalText)
            backupFile.writeText(tampered, Charsets.UTF_8)
            val corruptRes = LocalBackupManager.readBackup(dir)
            assertTrue(corruptRes is RestoreResult.Corrupted)
        } finally {
            dir.deleteRecursively()
        }
    }
}
