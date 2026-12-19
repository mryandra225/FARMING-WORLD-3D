package com.example.gameplay.system

import com.example.gameplay.model.ActionFeedback
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FarmingActionOutcome
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.InventoryCategory
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.TransactionRecord
import com.example.gameplay.model.TransactionType

/**
 * Pure Kotlin economy and inventory transaction engine.
 * Guarantees strict validation:
 * - No purchase when Coins are insufficient.
 * - No sale exceeding available stock.
 * - No duplicate purchase for already-owned permanent tools.
 * - Every successful transaction produces a consistent TransactionRecord.
 */
object EconomySystem {

    const val STARTING_COINS = 5_000

    fun buySeed(state: FarmSnapshot, crop: CropType, quantity: Int): FarmingActionOutcome {
        if (quantity <= 0) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Jumlah pembelian tidak valid."))
        }
        val totalCost = crop.seedPrice.toLong() * quantity.toLong()
        if (totalCost > state.coins.toLong()) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Error("Coins tidak cukup! Butuh ${formatCoins(totalCost.toInt())}, saldo ${formatCoins(state.coins)}.")
            )
        }
        val nextBalance = state.coins - totalCost.toInt()
        val nextSeeds = state.seedStock.toMutableMap().apply {
            put(crop, (get(crop) ?: 0) + quantity)
        }
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.SEEDS,
            itemName = "Benih ${crop.displayName}",
            quantity = quantity,
            unitPrice = crop.seedPrice,
            coinDelta = -totalCost.toInt(),
            balanceAfter = nextBalance,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBalance,
                seedStock = nextSeeds,
                transactions = (listOf(tx) + state.transactions).take(120)
            ),
            feedback = ActionFeedback.Success("Berhasil membeli $quantity× Benih ${crop.displayName} (-${formatCoins(totalCost.toInt())} Coins)."),
            newTransaction = tx
        )
    }

    fun buyFertilizer(state: FarmSnapshot, type: FertilizerType, quantity: Int): FarmingActionOutcome {
        if (quantity <= 0) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Jumlah pembelian tidak valid."))
        }
        val totalCost = type.price.toLong() * quantity.toLong()
        if (totalCost > state.coins.toLong()) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Error("Coins tidak cukup untuk ${type.displayName}! Butuh ${formatCoins(totalCost.toInt())}.")
            )
        }
        val nextBalance = state.coins - totalCost.toInt()
        val nextStock = state.fertilizerStock.toMutableMap().apply {
            put(type, (get(type) ?: 0) + quantity)
        }
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.SEEDS, // grouped with consumable supplies
            itemName = type.displayName,
            quantity = quantity,
            unitPrice = type.price,
            coinDelta = -totalCost.toInt(),
            balanceAfter = nextBalance,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBalance,
                fertilizerStock = nextStock,
                transactions = (listOf(tx) + state.transactions).take(120)
            ),
            feedback = ActionFeedback.Success("Berhasil membeli $quantity× ${type.displayName} (-${formatCoins(totalCost.toInt())} Coins)."),
            newTransaction = tx
        )
    }

    fun buyTool(state: FarmSnapshot, tool: ToolItemType): FarmingActionOutcome {
        if (state.ownedTools.contains(tool)) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Info("${tool.displayName} sudah dimiliki di gudang peralatan.")
            )
        }
        if (tool.price > state.coins) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Error("Coins tidak cukup! Butuh ${formatCoins(tool.price)} untuk ${tool.displayName}.")
            )
        }
        val nextBalance = state.coins - tool.price
        val nextTools = state.ownedTools + tool
        val tx = TransactionRecord(
            type = TransactionType.BUY,
            category = InventoryCategory.TOOLS,
            itemName = tool.displayName,
            quantity = 1,
            unitPrice = tool.price,
            coinDelta = -tool.price,
            balanceAfter = nextBalance,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBalance,
                ownedTools = nextTools,
                transactions = (listOf(tx) + state.transactions).take(120)
            ),
            feedback = ActionFeedback.Success("Berhasil membeli ${tool.displayName}! Efek aktif di pertanian."),
            newTransaction = tx
        )
    }

    fun sellHarvest(state: FarmSnapshot, crop: CropType, quantity: Int): FarmingActionOutcome {
        val currentStock = state.harvestInventory[crop] ?: 0
        if (quantity <= 0) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Jumlah penjualan harus lebih dari 0."))
        }
        if (quantity > currentStock) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Error("Stok ${crop.displayName} tidak cukup! Tersedia $currentStock unit.")
            )
        }
        val earned = crop.sellPrice * quantity
        val nextBalance = state.coins + earned
        val nextInv = state.harvestInventory.toMutableMap().apply {
            put(crop, currentStock - quantity)
        }
        val tx = TransactionRecord(
            type = TransactionType.SELL,
            category = InventoryCategory.HARVEST,
            itemName = crop.displayName,
            quantity = quantity,
            unitPrice = crop.sellPrice,
            coinDelta = earned,
            balanceAfter = nextBalance,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBalance,
                harvestInventory = nextInv,
                transactions = (listOf(tx) + state.transactions).take(120)
            ),
            feedback = ActionFeedback.Success("Terjual $quantity× ${crop.displayName} (+${formatCoins(earned)} Coins)."),
            newTransaction = tx
        )
    }

    fun sellAnimalProduct(state: FarmSnapshot, product: AnimalProductType, quantity: Int): FarmingActionOutcome {
        val currentStock = state.animalProductInventory[product] ?: 0
        if (quantity <= 0) {
            return FarmingActionOutcome(state, ActionFeedback.Error("Jumlah penjualan harus lebih dari 0."))
        }
        if (quantity > currentStock) {
            return FarmingActionOutcome(
                state,
                ActionFeedback.Error("Stok ${product.displayName} tidak cukup! Tersedia $currentStock unit.")
            )
        }
        val earned = product.sellPrice * quantity
        val nextBalance = state.coins + earned
        val nextInv = state.animalProductInventory.toMutableMap().apply {
            put(product, currentStock - quantity)
        }
        val tx = TransactionRecord(
            type = TransactionType.SELL,
            category = InventoryCategory.ANIMAL_PRODUCTS,
            itemName = product.displayName,
            quantity = quantity,
            unitPrice = product.sellPrice,
            coinDelta = earned,
            balanceAfter = nextBalance,
            gameDay = state.day,
            gameTime = state.formattedTime
        )
        return FarmingActionOutcome(
            snapshot = state.copy(
                coins = nextBalance,
                animalProductInventory = nextInv,
                transactions = (listOf(tx) + state.transactions).take(120)
            ),
            feedback = ActionFeedback.Success("Terjual $quantity× ${product.displayName} (+${formatCoins(earned)} Coins)."),
            newTransaction = tx
        )
    }

    fun formatCoins(amount: Int): String = String.format(java.util.Locale("id", "ID"), "%,d", amount)
}
