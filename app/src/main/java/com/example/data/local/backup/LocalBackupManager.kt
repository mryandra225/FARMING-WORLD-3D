package com.example.data.local.backup

import com.example.gameplay.model.AchievementId
import com.example.gameplay.model.AchievementProgress
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.AnimalState
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.MissionId
import com.example.gameplay.model.MissionProgress
import com.example.gameplay.model.PlacedBuilding
import com.example.gameplay.model.PlayerStats
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.VehicleState
import com.example.gameplay.model.VehicleType
import com.example.gameplay.model.WorldExpansionRegistry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

sealed class BackupResult {
    data class Success(val path: String, val sizeBytes: Int) : BackupResult()
    data class Error(val reason: String) : BackupResult()
}

sealed class RestoreResult {
    data class Restored(val snapshot: FarmSnapshot) : RestoreResult()
    data class Corrupted(val reason: String) : RestoreResult()
    data object Missing : RestoreResult()
}

/**
 * Offline local JSON backup & corruption-detection engine using SHA-256 checksums.
 * Stores backups atomically via write-to-temp + rename so sudden crashes never corrupt the backup.
 */
object LocalBackupManager {

    const val BACKUP_FILENAME = "farming_world_3d_backup.json"
    private const val FORMAT_VERSION = 3

    fun serializeToBackupJson(snapshot: FarmSnapshot): String {
        val payload = JSONObject().apply {
            put("version", FORMAT_VERSION)
            put("coins", snapshot.coins)
            put("day", snapshot.day)
            put("gameMinutesOfDay", snapshot.gameMinutesOfDay.toDouble())
            put("totalHarvested", snapshot.totalHarvested)
            put("activeVehicle", snapshot.activeVehicleType?.id ?: JSONObject.NULL)

            put("stats", JSONObject().apply {
                put("level", snapshot.stats.level)
                put("xp", snapshot.stats.xp)
                put("totalPlowed", snapshot.stats.totalPlowed)
                put("totalPlanted", snapshot.stats.totalPlanted)
                put("totalWatered", snapshot.stats.totalWatered)
                put("totalHarvested", snapshot.stats.totalHarvested)
                put("totalEarnedCoins", snapshot.stats.totalEarnedCoins)
                put("totalAnimalFed", snapshot.stats.totalAnimalFed)
                put("totalProductsCollected", snapshot.stats.totalProductsCollected)
                put("tutorialCompleted", snapshot.stats.tutorialCompleted)
                put("tutorialStep", snapshot.stats.tutorialStep)
            })

            put("plots", JSONArray().apply {
                snapshot.plots.forEach { p ->
                    put(JSONObject().apply {
                        put("plotId", p.plotId)
                        put("label", p.label)
                        put("gridX", p.gridX)
                        put("gridZ", p.gridZ)
                        put("status", p.status.name)
                        put("cropId", p.cropType?.id ?: JSONObject.NULL)
                        put("growthProgress", p.growthProgress.toDouble())
                        put("moisture", p.moisture.toDouble())
                        put("wateredCount", p.wateredCount)
                        put("fertilized", p.fertilized)
                        put("yieldBonus", p.yieldBonus)
                    })
                }
            })

            put("seeds", JSONObject().apply {
                snapshot.seedStock.forEach { (k, v) -> put(k.id, v) }
            })
            put("fertilizers", JSONObject().apply {
                snapshot.fertilizerStock.forEach { (k, v) -> put(k.id, v) }
            })
            put("harvests", JSONObject().apply {
                snapshot.harvestInventory.forEach { (k, v) -> put(k.id, v) }
            })
            put("animalProducts", JSONObject().apply {
                snapshot.animalProductInventory.forEach { (k, v) -> put(k.id, v) }
            })
            put("tools", JSONArray().apply {
                snapshot.ownedTools.forEach { put(it.id) }
            })
            put("animals", JSONArray().apply {
                snapshot.animals.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("typeId", a.type.id)
                        put("level", a.level)
                        put("health", a.health.toDouble())
                        put("hunger", a.hunger.toDouble())
                        put("productionProgress", a.productionProgress.toDouble())
                        put("homeX", a.homeX.toDouble())
                        put("homeZ", a.homeZ.toDouble())
                    })
                }
            })
            put("buildings", JSONArray().apply {
                snapshot.buildings.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("typeId", b.type.id)
                        put("slotId", b.slotId)
                        put("worldX", b.worldX.toDouble())
                        put("worldZ", b.worldZ.toDouble())
                        put("level", b.level)
                        put("productionProgress", b.productionProgress.toDouble())
                    })
                }
            })
            put("vehicles", JSONArray().apply {
                snapshot.vehicles.forEach { v ->
                    put(JSONObject().apply {
                        put("typeId", v.type.id)
                        put("level", v.level)
                        put("worldX", v.worldX.toDouble())
                        put("worldZ", v.worldZ.toDouble())
                        put("headingDegY", v.headingDegY.toDouble())
                    })
                }
            })
            put("missions", JSONArray().apply {
                snapshot.missions.forEach { m ->
                    put(JSONObject().apply {
                        put("name", m.mission.name)
                        put("progress", m.progress)
                        put("claimed", m.claimed)
                    })
                }
            })
            put("achievements", JSONArray().apply {
                snapshot.achievements.forEach { a ->
                    put(JSONObject().apply {
                        put("name", a.achievement.name)
                        put("progress", a.progress)
                        put("claimed", a.claimed)
                    })
                }
            })
        }

        val payloadStr = payload.toString()
        val wrapper = JSONObject().apply {
            put("checksum", sha256(payloadStr))
            put("payload", payloadStr)
        }
        return wrapper.toString()
    }

    fun deserializeAndVerify(rawJson: String): RestoreResult {
        return try {
            val wrapper = JSONObject(rawJson)
            val expectedChecksum = wrapper.getString("checksum")
            val payloadStr = wrapper.getString("payload")
            if (sha256(payloadStr) != expectedChecksum) {
                return RestoreResult.Corrupted("Checksum backup tidak cocok (data rusak/berubah).")
            }
            val p = JSONObject(payloadStr)
            if (p.optInt("version", 0) < 1) {
                return RestoreResult.Corrupted("Versi format backup tidak valid.")
            }

            val plotsArr = p.getJSONArray("plots")
            val plots = (0 until plotsArr.length()).map { i ->
                val o = plotsArr.getJSONObject(i)
                PlotState(
                    plotId = o.getString("plotId"),
                    label = o.optString("label", "Petak Lahan"),
                    gridX = o.optInt("gridX", 0),
                    gridZ = o.optInt("gridZ", 0),
                    status = PlotStatus.entries.firstOrNull { it.name == o.optString("status") } ?: PlotStatus.EMPTY,
                    cropType = if (o.isNull("cropId")) null else CropType.fromId(o.optString("cropId")),
                    growthProgress = o.optDouble("growthProgress", 0.0).toFloat().coerceIn(0f, 1f),
                    moisture = o.optDouble("moisture", 0.0).toFloat().coerceIn(0f, 1f),
                    wateredCount = o.optInt("wateredCount", 0),
                    fertilized = o.optBoolean("fertilized", false),
                    yieldBonus = o.optInt("yieldBonus", 0)
                )
            }

            val seedsObj = p.optJSONObject("seeds") ?: JSONObject()
            val seeds = CropType.entries.associateWith { seedsObj.optInt(it.id, 0).coerceAtLeast(0) }

            val fertObj = p.optJSONObject("fertilizers") ?: JSONObject()
            val ferts = FertilizerType.entries.associateWith { fertObj.optInt(it.id, 0).coerceAtLeast(0) }

            val harvObj = p.optJSONObject("harvests") ?: JSONObject()
            val harvests = CropType.entries.associateWith { harvObj.optInt(it.id, 0).coerceAtLeast(0) }

            val animProdObj = p.optJSONObject("animalProducts") ?: JSONObject()
            val animProds = AnimalProductType.entries.associateWith { animProdObj.optInt(it.id, 0).coerceAtLeast(0) }

            val toolsArr = p.optJSONArray("tools") ?: JSONArray()
            val tools = buildSet {
                add(ToolItemType.WOODEN_HOE)
                for (i in 0 until toolsArr.length()) {
                    ToolItemType.fromId(toolsArr.optString(i))?.let { add(it) }
                }
            }

            val animArr = p.optJSONArray("animals") ?: JSONArray()
            val animals = (0 until animArr.length()).mapNotNull { i ->
                val o = animArr.getJSONObject(i)
                val t = AnimalType.fromId(o.optString("typeId")) ?: return@mapNotNull null
                AnimalState(
                    id = o.getString("id"),
                    type = t,
                    level = o.optInt("level", 1).coerceIn(1, 5),
                    health = o.optDouble("health", 100.0).toFloat().coerceIn(0f, 100f),
                    hunger = o.optDouble("hunger", 80.0).toFloat().coerceIn(0f, 100f),
                    productionProgress = o.optDouble("productionProgress", 0.0).toFloat().coerceIn(0f, 1f),
                    homeX = o.optDouble("homeX", 0.0).toFloat(),
                    homeZ = o.optDouble("homeZ", 4.5).toFloat()
                )
            }

            val bldArr = p.optJSONArray("buildings") ?: JSONArray()
            val buildings = (0 until bldArr.length()).mapNotNull { i ->
                val o = bldArr.getJSONObject(i)
                val t = BuildingType.fromId(o.optString("typeId")) ?: return@mapNotNull null
                PlacedBuilding(
                    id = o.getString("id"),
                    type = t,
                    slotId = o.optString("slotId"),
                    worldX = o.optDouble("worldX", 0.0).toFloat(),
                    worldZ = o.optDouble("worldZ", 0.0).toFloat(),
                    level = o.optInt("level", 1).coerceIn(1, 5),
                    productionProgress = o.optDouble("productionProgress", 0.0).toFloat().coerceIn(0f, 1f)
                )
            }.ifEmpty { WorldExpansionRegistry.starterBuildings }

            val vehArr = p.optJSONArray("vehicles") ?: JSONArray()
            val vehicles = (0 until vehArr.length()).mapNotNull { i ->
                val o = vehArr.getJSONObject(i)
                val t = VehicleType.fromId(o.optString("typeId")) ?: return@mapNotNull null
                VehicleState(
                    type = t,
                    level = o.optInt("level", 1).coerceIn(1, 5),
                    worldX = o.optDouble("worldX", 1.9).toFloat(),
                    worldZ = o.optDouble("worldZ", -0.45).toFloat(),
                    headingDegY = o.optDouble("headingDegY", 0.0).toFloat()
                )
            }

            val sObj = p.optJSONObject("stats") ?: JSONObject()
            val stats = PlayerStats(
                level = sObj.optInt("level", 1).coerceAtLeast(1),
                xp = sObj.optInt("xp", 0).coerceAtLeast(0),
                totalPlowed = sObj.optInt("totalPlowed", 0),
                totalPlanted = sObj.optInt("totalPlanted", 0),
                totalWatered = sObj.optInt("totalWatered", 0),
                totalHarvested = sObj.optInt("totalHarvested", 0),
                totalEarnedCoins = sObj.optInt("totalEarnedCoins", 0),
                totalAnimalFed = sObj.optInt("totalAnimalFed", 0),
                totalProductsCollected = sObj.optInt("totalProductsCollected", 0),
                tutorialCompleted = sObj.optBoolean("tutorialCompleted", false),
                tutorialStep = sObj.optInt("tutorialStep", 0)
            )

            val mArr = p.optJSONArray("missions") ?: JSONArray()
            val mMap = (0 until mArr.length()).associate { i ->
                val o = mArr.getJSONObject(i)
                o.optString("name") to (o.optInt("progress", 0) to o.optBoolean("claimed", false))
            }
            val missions = MissionId.entries.map { id ->
                val entry = mMap[id.name]
                MissionProgress(id, entry?.first ?: 0, entry?.second ?: false)
            }

            val aArr = p.optJSONArray("achievements") ?: JSONArray()
            val aMap = (0 until aArr.length()).associate { i ->
                val o = aArr.getJSONObject(i)
                o.optString("name") to (o.optInt("progress", 0) to o.optBoolean("claimed", false))
            }
            val achievements = AchievementId.entries.map { id ->
                val entry = aMap[id.name]
                AchievementProgress(id, entry?.first ?: 0, entry?.second ?: false)
            }

            val activeVeh = if (p.isNull("activeVehicle")) null else VehicleType.fromId(p.optString("activeVehicle"))

            RestoreResult.Restored(
                FarmSnapshot(
                    coins = p.optInt("coins", 5_000).coerceAtLeast(0),
                    day = p.optInt("day", 1).coerceAtLeast(1),
                    gameMinutesOfDay = p.optDouble("gameMinutesOfDay", 480.0).toFloat(),
                    totalHarvested = p.optInt("totalHarvested", 0).coerceAtLeast(0),
                    plots = plots,
                    seedStock = seeds,
                    fertilizerStock = ferts,
                    harvestInventory = harvests,
                    animalProductInventory = animProds,
                    ownedTools = tools,
                    animals = animals,
                    buildings = buildings,
                    vehicles = vehicles,
                    activeVehicleType = activeVeh,
                    missions = missions,
                    achievements = achievements,
                    stats = stats
                )
            )
        } catch (t: Throwable) {
            RestoreResult.Corrupted("Gagal membaca file backup: ${t.message ?: "format rusak"}")
        }
    }

    fun writeBackupAtomic(directory: File, snapshot: FarmSnapshot): BackupResult {
        return try {
            if (!directory.exists()) directory.mkdirs()
            val json = serializeToBackupJson(snapshot)
            val tmp = File(directory, "$BACKUP_FILENAME.tmp")
            val target = File(directory, BACKUP_FILENAME)
            tmp.writeText(json, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                tmp.delete()
            }
            BackupResult.Success(target.absolutePath, json.toByteArray(Charsets.UTF_8).size)
        } catch (t: Throwable) {
            BackupResult.Error(t.message ?: "Gagal menyimpan backup lokal.")
        }
    }

    fun readBackup(directory: File): RestoreResult {
        val target = File(directory, BACKUP_FILENAME)
        if (!target.exists()) return RestoreResult.Missing
        return try {
            deserializeAndVerify(target.readText(Charsets.UTF_8))
        } catch (t: Throwable) {
            RestoreResult.Corrupted(t.message ?: "File backup tidak dapat dibaca.")
        }
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
