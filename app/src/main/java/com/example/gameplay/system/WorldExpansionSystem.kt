package com.example.gameplay.system

import com.example.core.math.Aabb
import com.example.gameplay.model.AchievementId
import com.example.gameplay.model.ActionFeedback
import com.example.gameplay.model.AnimalState
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FarmingActionOutcome
import com.example.gameplay.model.FarmingEffectType
import com.example.gameplay.model.InventoryCategory
import com.example.gameplay.model.MissionId
import com.example.gameplay.model.PlacedBuilding
import com.example.gameplay.model.PlayerStats
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.TransactionRecord
import com.example.gameplay.model.TransactionType
import com.example.gameplay.model.VehicleState
import com.example.gameplay.model.VehicleType
import com.example.gameplay.model.WorldExpansionRegistry

/**
 * Pure Kotlin rules engine handling Animals, Buildings (anti-overlap placement & upgrades),
 * Vehicles (purchase, driving collision check, real gameplay tasks), Missions, Achievements, and XP/Level.
 */
object WorldExpansionSystem {

    const val FEED_COST = 15

    // ---- XP & LEVEL ----
    fun grantXp(stats: PlayerStats, amount: Int): PlayerStats {
        var lvl = stats.level
        var xp = stats.xp + amount
        while (xp >= (120 + (lvl - 1) * 90)) {
            xp -= (120 + (lvl - 1) * 90)
            lvl += 1
        }
        return stats.copy(level = lvl, xp = xp)
    }

    fun syncProgress(state: FarmSnapshot): FarmSnapshot {
        val nextAchievements = state.achievements.map { ap ->
            val count = when (ap.achievement) {
                AchievementId.FIRST_HARVEST -> state.totalHarvested
                AchievementId.MASTER_FARMER -> state.totalHarvested
                AchievementId.BUILDER -> state.buildings.size
                AchievementId.RANCHER -> state.animals.size
                AchievementId.MECHANIC -> state.vehicles.size
                AchievementId.TRADER -> state.coins
            }
            ap.copy(progress = maxOf(ap.progress, count))
        }
        return state.copy(achievements = nextAchievements)
    }

    fun incrementMission(state: FarmSnapshot, missionId: MissionId, amount: Int = 1): FarmSnapshot {
        val next = state.missions.map { m ->
            if (m.mission == missionId && !m.claimed) {
                m.copy(progress = (m.progress + amount).coerceAtMost(m.mission.targetCount))
            } else m
        }
        return state.copy(missions = next)
    }

    fun claimMission(state: FarmSnapshot, missionId: MissionId): FarmingActionOutcome {
        val mp = state.missions.firstOrNull { it.mission == missionId }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Misi tidak ditemukan."))
        if (mp.claimed) return FarmingActionOutcome(state, ActionFeedback.Info("Hadiah misi sudah diklaim."))
        if (!mp.isComplete) return FarmingActionOutcome(state, ActionFeedback.Info("Selesaikan target misi terlebih dahulu."))

        val nextMissions = state.missions.map { if (it.mission == missionId) it.copy(claimed = true) else it }
        val nextStats = grantXp(state.stats, missionId.rewardXp)
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = state.coins + missionId.rewardCoins,
                missions = nextMissions,
                stats = nextStats
            ),
            feedback = ActionFeedback.Success("Hadiah misi: +${missionId.rewardCoins} Coins & +${missionId.rewardXp} XP!")
        )
    }

    fun claimAchievement(state: FarmSnapshot, id: AchievementId): FarmingActionOutcome {
        val ap = state.achievements.firstOrNull { it.achievement == id }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Achievement tidak ditemukan."))
        if (ap.claimed) return FarmingActionOutcome(state, ActionFeedback.Info("Achievement sudah diklaim."))
        if (!ap.isComplete) return FarmingActionOutcome(state, ActionFeedback.Info("Target achievement belum tercapai."))

        val nextAch = state.achievements.map { if (it.achievement == id) it.copy(claimed = true) else it }
        val nextStats = grantXp(state.stats, id.rewardXp)
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = state.coins + id.rewardCoins,
                achievements = nextAch,
                stats = nextStats
            ),
            feedback = ActionFeedback.Success("Achievement '${id.title}': +${id.rewardCoins} Coins & +${id.rewardXp} XP!")
        )
    }

    // ---- ANIMALS ----
    fun buyAnimal(state: FarmSnapshot, type: AnimalType): FarmingActionOutcome {
        if (state.animals.size >= 8) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Kapasitas kandang penuh (maksimal 8 hewan)."))
        }
        if (state.coins < type.price) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk membeli ${type.displayName}."))
        }
        val idx = state.animals.size
        // Spread animals cleanly in the sunlit south-east pasture pen
        val homeX = -1.6f + (idx % 4) * 1.15f
        val homeZ = 5.05f - (idx / 4) * 0.9f
        val nextAnimal = AnimalState(
            id = "animal_${type.id}_${System.currentTimeMillis() % 100000}_$idx",
            type = type,
            homeX = homeX,
            homeZ = homeZ
        )
        val nextBal = state.coins - type.price
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.ANIMAL_PRODUCTS,
            itemName = "Ternak ${type.displayName}",
            quantity = 1,
            unitPrice = type.price,
            coinDelta = -type.price,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        val nextState = syncProgress(
            state.copy(
                coins = nextBal,
                animals = state.animals + nextAnimal,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats, 35)
            )
        )
        return FarmingActionOutcome(
            snapshot = nextState,
            feedback = ActionFeedback.Success("${type.displayName} ditambahkan ke peternakan! (-${EconomySystem.formatCoins(type.price)} Coins)"),
            newTransaction = tx
        )
    }

    fun feedAnimal(state: FarmSnapshot, animalId: String): FarmingActionOutcome {
        val animal = state.animals.firstOrNull { it.id == animalId }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Hewan tidak ditemukan."))
        if (state.coins < FEED_COST) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk pakan ($FEED_COST Coins)."))
        }
        val nextAnimals = state.animals.map {
            if (it.id == animalId) {
                it.copy(
                    hunger = 100f,
                    health = (it.health + 12f).coerceAtMost(100f)
                )
            } else it
        }
        val nextBal = state.coins - FEED_COST
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.ANIMAL_PRODUCTS,
            itemName = "Pakan ${animal.type.displayName}",
            quantity = 1,
            unitPrice = FEED_COST,
            coinDelta = -FEED_COST,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        val nextState = incrementMission(
            state.copy(
                coins = nextBal,
                animals = nextAnimals,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats.copy(totalAnimalFed = state.stats.totalAnimalFed + 1), 15)
            ),
            MissionId.FEED_ANIMAL_2
        )
        return FarmingActionOutcome(
            snapshot = nextState,
            feedback = ActionFeedback.Success("${animal.type.displayName} diberi makan & lebih sehat! (-$FEED_COST Coins)"),
            newTransaction = tx
        )
    }

    fun upgradeAnimal(state: FarmSnapshot, animalId: String): FarmingActionOutcome {
        val animal = state.animals.firstOrNull { it.id == animalId }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Hewan tidak ditemukan."))
        if (animal.level >= 5) {
            return FarmingActionOutcome(state, ActionFeedback.Info("${animal.type.displayName} sudah Level Maksimal (5)."))
        }
        val cost = animal.upgradeCost
        if (state.coins < cost) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk upgrade ($cost Coins)."))
        }
        val nextBal = state.coins - cost
        val nextAnimals = state.animals.map {
            if (it.id == animalId) it.copy(level = it.level + 1, health = 100f) else it
        }
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.ANIMAL_PRODUCTS,
            itemName = "Upgrade ${animal.type.displayName} Lv.${animal.level + 1}",
            quantity = 1,
            unitPrice = cost,
            coinDelta = -cost,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBal,
                animals = nextAnimals,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats, 40)
            ),
            feedback = ActionFeedback.Success("${animal.type.displayName} naik ke Level ${animal.level + 1}!"),
            newTransaction = tx
        )
    }

    fun collectAnimalProduct(state: FarmSnapshot, animalId: String): FarmingActionOutcome {
        val animal = state.animals.firstOrNull { it.id == animalId }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Hewan tidak ditemukan."))
        if (!animal.isProductReady) {
            return FarmingActionOutcome(state, ActionFeedback.Info("Produk ${animal.type.displayName} belum siap diambil."))
        }
        val qty = 1 + (animal.level - 1) / 2
        val prod = animal.type.productType
        val nextInv = state.animalProductInventory.toMutableMap().apply {
            put(prod, (get(prod) ?: 0) + qty)
        }
        val nextAnimals = state.animals.map {
            if (it.id == animalId) it.copy(productionProgress = 0f) else it
        }
        return FarmingActionOutcome(
            snapshot = state.copy(
                animals = nextAnimals,
                animalProductInventory = nextInv,
                stats = grantXp(state.stats.copy(totalProductsCollected = state.stats.totalProductsCollected + qty), 25)
            ),
            feedback = ActionFeedback.Success("Mengambil $qty× ${prod.displayName} ke Gudang!")
        )
    }

    // ---- BUILDINGS (Anti-overlap placement + Upgrade + Production) ----
    fun canPlaceBuildingAt(state: FarmSnapshot, slotId: String): Boolean {
        val slot = WorldExpansionRegistry.buildSlots.firstOrNull { it.slotId == slotId } ?: return false
        return state.buildings.none { it.slotId == slotId } &&
            state.buildings.none { b ->
                val dx = kotlin.math.abs(b.worldX - slot.worldX)
                val dz = kotlin.math.abs(b.worldZ - slot.worldZ)
                dx < 1.85f && dz < 1.65f
            }
    }

    fun buyAndPlaceBuilding(state: FarmSnapshot, type: BuildingType, slotId: String): FarmingActionOutcome {
        if (type.starterOwned) {
            return FarmingActionOutcome(state, ActionFeedback.Info("${type.displayName} sudah tersedia di pertanian."))
        }
        if (state.buildings.any { it.type == type }) {
            return FarmingActionOutcome(state, ActionFeedback.Info("${type.displayName} sudah dibangun."))
        }
        if (!canPlaceBuildingAt(state, slotId)) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Lokasi tersebut sudah terisi bangunan lain."))
        }
        if (state.coins < type.price) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk ${type.displayName} (${EconomySystem.formatCoins(type.price)})."))
        }
        val slot = WorldExpansionRegistry.buildSlots.first { it.slotId == slotId }
        val placed = PlacedBuilding(
            id = "bld_${type.id}",
            type = type,
            slotId = slotId,
            worldX = slot.worldX,
            worldZ = slot.worldZ,
            level = 1
        )
        val nextBal = state.coins - type.price
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.TOOLS,
            itemName = "Bangun ${type.displayName}",
            quantity = 1,
            unitPrice = type.price,
            coinDelta = -type.price,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        val nextState = syncProgress(
            state.copy(
                coins = nextBal,
                buildings = state.buildings + placed,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats, 65)
            )
        )
        return FarmingActionOutcome(
            snapshot = nextState,
            feedback = ActionFeedback.Success("${type.displayName} selesai dibangun di ${slot.label}!"),
            newTransaction = tx
        )
    }

    fun upgradeBuilding(state: FarmSnapshot, buildingId: String): FarmingActionOutcome {
        val b = state.buildings.firstOrNull { it.id == buildingId }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Bangunan tidak ditemukan."))
        if (b.level >= 5) {
            return FarmingActionOutcome(state, ActionFeedback.Info("${b.type.displayName} sudah Level Maksimal (5)."))
        }
        val cost = b.upgradeCost
        if (state.coins < cost) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk upgrade ($cost Coins)."))
        }
        val nextBal = state.coins - cost
        val nextBlds = state.buildings.map {
            if (it.id == buildingId) it.copy(level = it.level + 1) else it
        }
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.TOOLS,
            itemName = "Upgrade ${b.type.displayName} Lv.${b.level + 1}",
            quantity = 1,
            unitPrice = cost,
            coinDelta = -cost,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBal,
                buildings = nextBlds,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats, 50)
            ),
            feedback = ActionFeedback.Success("${b.type.displayName} ditingkatkan ke Level ${b.level + 1}!"),
            newTransaction = tx
        )
    }

    fun collectBuildingProduct(state: FarmSnapshot, buildingId: String): FarmingActionOutcome {
        val b = state.buildings.firstOrNull { it.id == buildingId }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Bangunan tidak ditemukan."))
        val prod = b.type.producesProduct
            ?: return FarmingActionOutcome(state, ActionFeedback.Info("${b.type.displayName} memberi efek pasif otomatis."))
        if (!b.isProductReady) {
            return FarmingActionOutcome(state, ActionFeedback.Info("Produksi ${b.type.displayName} belum selesai."))
        }
        val qty = 1 + (b.level - 1) / 2
        val nextInv = state.animalProductInventory.toMutableMap().apply {
            put(prod, (get(prod) ?: 0) + qty)
        }
        val nextBlds = state.buildings.map {
            if (it.id == buildingId) it.copy(productionProgress = 0f) else it
        }
        return FarmingActionOutcome(
            snapshot = state.copy(
                buildings = nextBlds,
                animalProductInventory = nextInv,
                stats = grantXp(state.stats.copy(totalProductsCollected = state.stats.totalProductsCollected + qty), 30)
            ),
            feedback = ActionFeedback.Success("Mengambil $qty× ${prod.displayName} dari ${b.type.displayName}!")
        )
    }

    // ---- VEHICLES (Buy, Upgrade, Safe Collision Driving, Gameplay Task) ----
    fun buyVehicle(state: FarmSnapshot, type: VehicleType): FarmingActionOutcome {
        if (state.vehicles.any { it.type == type }) {
            return FarmingActionOutcome(state, ActionFeedback.Info("${type.displayName} sudah dimiliki."))
        }
        if (state.coins < type.price) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk ${type.displayName}."))
        }
        val v = VehicleState(type = type, worldX = 1.9f, worldZ = -0.45f)
        val nextBal = state.coins - type.price
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.TOOLS,
            itemName = "Beli ${type.displayName}",
            quantity = 1,
            unitPrice = type.price,
            coinDelta = -type.price,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        val nextState = syncProgress(
            state.copy(
                coins = nextBal,
                vehicles = state.vehicles + v,
                activeVehicleType = type,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats, 60)
            )
        )
        return FarmingActionOutcome(
            snapshot = nextState,
            feedback = ActionFeedback.Success("${type.displayName} siap digunakan di area pertanian!"),
            newTransaction = tx
        )
    }

    fun upgradeVehicle(state: FarmSnapshot, type: VehicleType): FarmingActionOutcome {
        val v = state.vehicles.firstOrNull { it.type == type }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Kendaraan belum dimiliki."))
        if (v.level >= 5) return FarmingActionOutcome(state, ActionFeedback.Info("${type.displayName} sudah Level Maksimal."))
        val cost = v.upgradeCost
        if (state.coins < cost) return FarmingActionOutcome(state, ActionFeedback.Error("Coins tidak cukup untuk upgrade ($cost Coins)."))
        val nextBal = state.coins - cost
        val nextVehicles = state.vehicles.map { if (it.type == type) it.copy(level = it.level + 1) else it }
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.TOOLS,
            itemName = "Upgrade ${type.displayName} Lv.${v.level + 1}",
            quantity = 1,
            unitPrice = cost,
            coinDelta = -cost,
            balanceAfter = nextBal,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBal,
                vehicles = nextVehicles,
                transactions = (listOf(tx) + state.transactions).take(120),
                stats = grantXp(state.stats, 45)
            ),
            feedback = ActionFeedback.Success("${type.displayName} naik ke Level ${v.level + 1}!"),
            newTransaction = tx
        )
    }

    /** Moves the active vehicle smoothly without colliding with buildings or the river. */
    fun driveActiveVehicle(state: FarmSnapshot, dx: Float, dz: Float): FarmSnapshot {
        val activeType = state.activeVehicleType ?: return state
        val v = state.vehicles.firstOrNull { it.type == activeType } ?: return state
        val speed = 0.42f + (v.level - 1) * 0.08f
        val targetX = (v.worldX + dx * speed).coerceIn(-5.2f, 3.3f) // keep west of river
        val targetZ = (v.worldZ + dz * speed).coerceIn(-4.2f, 4.4f)

        val blocked = state.buildings.any { b ->
            kotlin.math.abs(b.worldX - targetX) < 1.55f && kotlin.math.abs(b.worldZ - targetZ) < 1.35f
        }
        val finalX = if (blocked) v.worldX else targetX
        val finalZ = if (blocked) v.worldZ else targetZ
        val heading = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()

        val nextVehicles = state.vehicles.map {
            if (it.type == activeType) {
                it.copy(worldX = finalX, worldZ = finalZ, headingDegY = heading, isMoving = !blocked)
            } else it
        }
        return state.copy(vehicles = nextVehicles)
    }

    /** Executes the real gameplay ability of the active vehicle across the 6 farm plots. */
    fun executeVehicleTask(state: FarmSnapshot, preferredSeed: CropType): FarmingActionOutcome {
        val activeType = state.activeVehicleType
            ?: return FarmingActionOutcome(state, ActionFeedback.Info("Pilih kendaraan terlebih dahulu."))
        val v = state.vehicles.firstOrNull { it.type == activeType }
            ?: return FarmingActionOutcome(state, ActionFeedback.Error("Kendaraan belum dibeli."))

        return when (activeType) {
            VehicleType.TRACTOR, VehicleType.PLOW_MACHINE -> {
                var cur = state
                var count = 0
                for (p in cur.plots) {
                    if (p.status == PlotStatus.EMPTY) {
                        cur = FarmingSystem.plowPlot(cur, p.plotId).snapshot
                        count++
                    }
                }
                if (count == 0) FarmingActionOutcome(cur, ActionFeedback.Info("Semua petak sudah dibajak atau sedang ditanami."))
                else {
                    cur = incrementMission(cur.copy(stats = grantXp(cur.stats.copy(totalPlowed = cur.stats.totalPlowed + count), count * 12)), MissionId.PLOW_3, count)
                    FarmingActionOutcome(cur, ActionFeedback.Success("${activeType.displayName} membajak $count petak sekaligus!"), FarmingEffectType.PLOW)
                }
            }
            VehicleType.PLANTER_MACHINE -> {
                var cur = state
                var count = 0
                for (p in cur.plots) {
                    if (p.status == PlotStatus.PLOWED && (cur.seedStock[preferredSeed] ?: 0) > 0) {
                        cur = FarmingSystem.plantCrop(cur, p.plotId, preferredSeed).snapshot
                        count++
                    }
                }
                if (count == 0) FarmingActionOutcome(cur, ActionFeedback.Info("Pastikan ada petak dibajak & stok benih ${preferredSeed.displayName}."))
                else {
                    cur = incrementMission(cur.copy(stats = grantXp(cur.stats.copy(totalPlanted = cur.stats.totalPlanted + count), count * 14)), MissionId.PLANT_3, count)
                    FarmingActionOutcome(cur, ActionFeedback.Success("Mesin Penanam menanam $count× ${preferredSeed.displayName}!"), FarmingEffectType.PLANT)
                }
            }
            VehicleType.SPRAYER_MACHINE -> {
                var cur = state
                var count = 0
                for (p in cur.plots) {
                    if (p.status != PlotStatus.EMPTY) {
                        cur = FarmingSystem.waterPlot(cur, p.plotId).snapshot
                        count++
                    }
                }
                if (count == 0) FarmingActionOutcome(cur, ActionFeedback.Info("Belum ada petak yang siap disiram."))
                else {
                    cur = incrementMission(cur.copy(stats = grantXp(cur.stats.copy(totalWatered = cur.stats.totalWatered + count), count * 10)), MissionId.WATER_4, count)
                    FarmingActionOutcome(cur, ActionFeedback.Success("Mesin Penyiram menyiram $count petak lahan!"), FarmingEffectType.WATER)
                }
            }
            VehicleType.COMBINE_HARVESTER -> {
                var cur = state
                var count = 0
                for (p in cur.plots) {
                    if (p.status == PlotStatus.READY_TO_HARVEST) {
                        val before = cur.totalHarvested
                        cur = FarmingSystem.harvestPlot(cur, p.plotId).snapshot
                        val crop = p.cropType
                        if (crop != null && v.level >= 1) {
                            val inv = cur.harvestInventory.toMutableMap()
                            inv[crop] = (inv[crop] ?: 0) + 1 // Harvester bonus +1!
                            cur = cur.copy(harvestInventory = inv, totalHarvested = before + (cur.totalHarvested - before) + 1)
                        }
                        count++
                    }
                }
                if (count == 0) FarmingActionOutcome(cur, ActionFeedback.Info("Belum ada tanaman siap panen."))
                else {
                    cur = syncProgress(incrementMission(cur.copy(stats = grantXp(cur.stats.copy(totalHarvested = cur.totalHarvested), count * 20)), MissionId.HARVEST_2, count))
                    FarmingActionOutcome(cur, ActionFeedback.Success("Combine Harvester memanen $count petak (+bonus hasil)!"), FarmingEffectType.HARVEST)
                }
            }
            VehicleType.CARGO_TRUCK -> {
                var gross = 0
                var totalUnits = 0
                for ((crop, qty) in state.harvestInventory) {
                    gross += crop.sellPrice * qty
                    totalUnits += qty
                }
                if (totalUnits == 0) return FarmingActionOutcome(state, ActionFeedback.Info("Gudang hasil panen kosong untuk diantar."))
                val bonusPct = 15 + (v.level - 1) * 4
                val bonusTotal = (gross * (1f + bonusPct / 100f)).toInt()
                val nextBal = state.coins + bonusTotal
                val tx = TransactionRecord(
                    type = TransactionType.SELL,
                    category = InventoryCategory.HARVEST,
                    itemName = "Ekspor Truk ($totalUnits hasil panen)",
                    quantity = totalUnits,
                    unitPrice = if (totalUnits > 0) bonusTotal / totalUnits else 0,
                    coinDelta = bonusTotal,
                    balanceAfter = nextBal,
                    gameDay = state.day,
                    gameTime = state.formattedTime
                )
                val nextState = syncProgress(
                    incrementMission(
                        state.copy(
                            coins = nextBal,
                            harvestInventory = CropType.entries.associateWith { 0 },
                            transactions = (listOf(tx) + state.transactions).take(120),
                            stats = grantXp(state.stats.copy(totalEarnedCoins = state.stats.totalEarnedCoins + bonusTotal), 40)
                        ),
                        MissionId.SELL_ITEM_1
                    )
                )
                FarmingActionOutcome(
                    snapshot = nextState,
                    feedback = ActionFeedback.Success("Truk menjual $totalUnits hasil panen (+${EconomySystem.formatCoins(bonusTotal)} Coins, bonus +$bonusPct%)!"),
                    newTransaction = tx
                )
            }
        }
    }

    /** Advances animal needs/production, building production, and greenhouse crop bonus. */
    fun tickWorldSystems(state: FarmSnapshot, deltaGameMinutes: Float): FarmSnapshot {
        if (deltaGameMinutes <= 0f) return state

        // Greenhouse bonus accelerates all crops
        val greenhouse = state.buildings.firstOrNull { it.type == BuildingType.GREENHOUSE }
        val cropDelta = if (greenhouse != null) deltaGameMinutes * (1f + 0.25f * greenhouse.level) else deltaGameMinutes
        var cur = FarmingSystem.tickGameTime(state, cropDelta)

        // Animal hunger, health, and production
        val nextAnimals = cur.animals.map { a ->
            val nextHunger = (a.hunger - deltaGameMinutes * 0.45f).coerceIn(0f, 100f)
            val nextHealth = if (nextHunger < 20f) (a.health - deltaGameMinutes * 0.25f).coerceIn(10f, 100f)
            else (a.health + deltaGameMinutes * 0.1f).coerceAtMost(100f)
            val nextProd = (a.productionProgress + (deltaGameMinutes / a.type.produceMinutes) * a.productivity).coerceIn(0f, 1f)
            a.copy(hunger = nextHunger, health = nextHealth, productionProgress = nextProd)
        }

        // Building production
        val nextBuildings = cur.buildings.map { b ->
            val pMin = b.type.produceMinutes
            if (b.type.producesProduct != null && pMin > 0f) {
                val speed = 1f + (b.level - 1) * 0.22f
                b.copy(productionProgress = (b.productionProgress + (deltaGameMinutes / pMin) * speed).coerceIn(0f, 1f))
            } else b
        }

        return syncProgress(cur.copy(animals = nextAnimals, buildings = nextBuildings))
    }
}
