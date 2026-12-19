package com.example.gameplay.system

import com.example.gameplay.model.ActionFeedback
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FarmingActionOutcome
import com.example.gameplay.model.FarmingEffectType
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.model.ToolItemType

/**
 * Aturan inti sistem pertanian (Kotlin murni, terintegrasi penuh dengan Ekonomi, Pupuk, dan Peralatan).
 */
object FarmingSystem {

    const val MOISTURE_DECAY_PER_MINUTE = 0.011f

    fun plowPlot(state: FarmSnapshot, plotId: String): FarmingActionOutcome {
        val idx = state.plots.indexOfFirst { it.plotId == plotId }
        if (idx < 0) return FarmingActionOutcome(state, ActionFeedback.Error("Petak tanah tidak ditemukan."))
        val plot = state.plots[idx]
        if (plot.status != PlotStatus.EMPTY) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Info("${plot.label} sudah siap atau sedang ditanami.")
            )
        }
        val startingMoisture = if (state.ownedTools.contains(ToolItemType.IRON_HOE)) 0.35f else 0f
        val updated = plot.copy(
            status = PlotStatus.PLOWED,
            cropType = null,
            growthProgress = 0f,
            moisture = maxOf(plot.moisture, startingMoisture),
            wateredCount = 0,
            fertilized = false,
            yieldBonus = 0
        )
        val bonusMsg = if (startingMoisture > 0f) " (efek Cangkul Besi: lembap 35%)" else ""
        return FarmingActionOutcome(
            snapshot = replacePlot(state, idx, updated),
            feedback = ActionFeedback.Success("${plot.label} berhasil dibajak$bonusMsg."),
            effectType = FarmingEffectType.PLOW
        )
    }

    fun plantCrop(state: FarmSnapshot, plotId: String, crop: CropType): FarmingActionOutcome {
        val idx = state.plots.indexOfFirst { it.plotId == plotId }
        if (idx < 0) return FarmingActionOutcome(state, ActionFeedback.Error("Petak tanah tidak ditemukan."))
        val plot = state.plots[idx]
        if (plot.status != PlotStatus.PLOWED) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Info("Bajak ${plot.label} terlebih dahulu sebelum menanam.")
            )
        }
        val stock = state.seedStock[crop] ?: 0
        if (stock <= 0) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Error("Stok benih ${crop.displayName} habis. Beli di Toko Benih.")
            )
        }
        val updatedPlot = plot.copy(
            status = PlotStatus.PLANTED,
            cropType = crop,
            growthProgress = 0.05f,
            wateredCount = 0,
            fertilized = false,
            yieldBonus = 0
        )
        val nextSeeds = state.seedStock.toMutableMap().apply { put(crop, stock - 1) }
        return FarmingActionOutcome(
            snapshot = replacePlot(state, idx, updatedPlot).copy(seedStock = nextSeeds),
            feedback = ActionFeedback.Success("${crop.displayName} ditanam di ${plot.label} (sisa benih: ${stock - 1})."),
            effectType = FarmingEffectType.PLANT
        )
    }

    fun waterPlot(state: FarmSnapshot, plotId: String): FarmingActionOutcome {
        val idx = state.plots.indexOfFirst { it.plotId == plotId }
        if (idx < 0) return FarmingActionOutcome(state, ActionFeedback.Error("Petak tanah tidak ditemukan."))
        val plot = state.plots[idx]
        if (plot.status == PlotStatus.EMPTY) {
            return FarmingActionOutcome(state, ActionFeedback.Info("Bajak ${plot.label} terlebih dahulu sebelum disiram."))
        }
        val updated = plot.copy(
            moisture = 1f,
            wateredCount = (plot.wateredCount + 1).coerceAtMost(9)
        )
        return FarmingActionOutcome(
            snapshot = replacePlot(state, idx, updated),
            feedback = ActionFeedback.Success("${plot.label} disiram hingga lembap optimal."),
            effectType = FarmingEffectType.WATER
        )
    }

    fun fertilizePlot(
        state: FarmSnapshot,
        plotId: String,
        preferredType: FertilizerType? = null
    ): FarmingActionOutcome {
        val idx = state.plots.indexOfFirst { it.plotId == plotId }
        if (idx < 0) return FarmingActionOutcome(state, ActionFeedback.Error("Petak tanah tidak ditemukan."))
        val plot = state.plots[idx]
        if (plot.status != PlotStatus.PLANTED && plot.status != PlotStatus.GROWING) {
            return FarmingActionOutcome(state, ActionFeedback.Info("Pupuk digunakan pada tanaman yang sedang tumbuh."))
        }
        if (plot.fertilized) {
            return FarmingActionOutcome(state, ActionFeedback.Info("${plot.label} sudah diberi pupuk."))
        }
        val chosen = if (preferredType != null && (state.fertilizerStock[preferredType] ?: 0) > 0) {
            preferredType
        } else {
            // Use highest available tier if preferred isn't specified/stocked
            FertilizerType.entries.reversed().firstOrNull { (state.fertilizerStock[it] ?: 0) > 0 }
        }
        if (chosen == null) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Stok pupuk habis. Beli di Toko Pupuk."))
        }

        val currentQty = state.fertilizerStock[chosen] ?: 0
        val nextStock = state.fertilizerStock.toMutableMap().apply { put(chosen, (currentQty - 1).coerceAtLeast(0)) }

        val boostedProgress = (plot.growthProgress + chosen.growthBoost).coerceAtMost(1f)
        val nextStatus = when {
            boostedProgress >= 1f -> PlotStatus.READY_TO_HARVEST
            boostedProgress >= 0.35f -> PlotStatus.GROWING
            else -> PlotStatus.PLANTED
        }
        val updated = plot.copy(
            fertilized = true,
            yieldBonus = chosen.yieldBonus,
            growthProgress = boostedProgress,
            status = nextStatus
        )
        return FarmingActionOutcome(
            snapshot = replacePlot(state, idx, updated).copy(fertilizerStock = nextStock),
            feedback = ActionFeedback.Success("${plot.label} diberi ${chosen.displayName}! (+${(chosen.growthBoost * 100).toInt()}% tumbuh)."),
            effectType = FarmingEffectType.FERTILIZE
        )
    }

    fun harvestPlot(state: FarmSnapshot, plotId: String): FarmingActionOutcome {
        val idx = state.plots.indexOfFirst { it.plotId == plotId }
        if (idx < 0) return FarmingActionOutcome(state, ActionFeedback.Error("Petak tanah tidak ditemukan."))
        val plot = state.plots[idx]
        val crop = plot.cropType
        if (plot.status != PlotStatus.READY_TO_HARVEST || crop == null) {
            return FarmingActionOutcome(state, ActionFeedback.Info("Tanaman di ${plot.label} belum siap dipanen."))
        }
        val fertBonus = if (plot.fertilized) maxOf(1, plot.yieldBonus) else 0
        val sickleBonus = if (state.ownedTools.contains(ToolItemType.GOLDEN_SICKLE)) 1 else 0
        val yieldCount = crop.harvestYield + fertBonus + sickleBonus
        val nextInv = state.harvestInventory.toMutableMap().apply {
            put(crop, (get(crop) ?: 0) + yieldCount)
        }
        val resetPlot = plot.copy(
            status = PlotStatus.EMPTY,
            cropType = null,
            growthProgress = 0f,
            moisture = (plot.moisture * 0.3f).coerceIn(0f, 1f),
            wateredCount = 0,
            fertilized = false,
            yieldBonus = 0
        )
        val bonusText = if (sickleBonus > 0) " (termasuk +1 Sabit Emas)" else ""
        return FarmingActionOutcome(
            snapshot = replacePlot(state, idx, resetPlot).copy(
                harvestInventory = nextInv,
                totalHarvested = state.totalHarvested + yieldCount
            ),
            feedback = ActionFeedback.Success("Panen $yieldCount× ${crop.displayName}$bonusText! Masuk ke Gudang."),
            effectType = FarmingEffectType.HARVEST
        )
    }

    /** Advances game time and updates growth of every planted/growing plot. */
    fun tickGameTime(state: FarmSnapshot, deltaGameMinutes: Float): FarmSnapshot {
        if (deltaGameMinutes <= 0f) return state
        var nextMinutes = state.gameMinutesOfDay + deltaGameMinutes
        var nextDay = state.day
        while (nextMinutes >= 1440f) {
            nextMinutes -= 1440f
            nextDay += 1
        }
        var decayMultiplier = 1.0f
        if (state.ownedTools.contains(ToolItemType.COPPER_CAN)) decayMultiplier *= 0.7f
        if (state.ownedTools.contains(ToolItemType.LARGE_BUCKET)) decayMultiplier *= 0.8f

        val nextPlots = state.plots.map { plot ->
            val crop = plot.cropType
            val nextMoisture = (plot.moisture - deltaGameMinutes * MOISTURE_DECAY_PER_MINUTE * decayMultiplier).coerceIn(0f, 1f)
            if (crop == null || plot.status == PlotStatus.EMPTY || plot.status == PlotStatus.PLOWED || plot.status == PlotStatus.READY_TO_HARVEST) {
                plot.copy(moisture = nextMoisture)
            } else {
                val waterFactor = when {
                    plot.moisture >= 0.45f -> 1.15f
                    plot.moisture >= 0.15f -> 0.85f
                    else -> 0.35f
                }
                val fertFactor = if (plot.fertilized) 1.55f else 1.0f
                val deltaProgress = (deltaGameMinutes / crop.growDurationMinutes) * waterFactor * fertFactor
                val nextProgress = (plot.growthProgress + deltaProgress).coerceIn(0f, 1f)
                val nextStatus = when {
                    nextProgress >= 1f -> PlotStatus.READY_TO_HARVEST
                    nextProgress >= 0.35f -> PlotStatus.GROWING
                    else -> PlotStatus.PLANTED
                }
                plot.copy(
                    status = nextStatus,
                    growthProgress = nextProgress,
                    moisture = nextMoisture
                )
            }
        }
        return state.copy(
            day = nextDay,
            gameMinutesOfDay = nextMinutes,
            plots = nextPlots
        )
    }

    private fun replacePlot(state: FarmSnapshot, index: Int, plot: PlotState): FarmSnapshot {
        val next = state.plots.toMutableList()
        next[index] = plot
        return state.copy(plots = next)
    }
}
