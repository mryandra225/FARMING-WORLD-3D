package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FarmStateEntity::class,
        PlotEntity::class,
        SeedStockEntity::class,
        HarvestInventoryEntity::class,
        FertilizerStockEntity::class,
        AnimalProductStockEntity::class,
        ToolInventoryEntity::class,
        TransactionRecordEntity::class,
        AnimalEntity::class,
        PlacedBuildingEntity::class,
        VehicleEntity::class,
        MissionEntity::class,
        AchievementEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FarmDatabase : RoomDatabase() {
    abstract fun farmDao(): FarmDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE farm_plots ADD COLUMN yieldBonus INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS fertilizer_stock (fertilizerId TEXT NOT NULL PRIMARY KEY, quantity INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS animal_product_stock (productId TEXT NOT NULL PRIMARY KEY, quantity INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS tool_inventory (toolId TEXT NOT NULL PRIMARY KEY, owned INTEGER NOT NULL)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transaction_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        typeName TEXT NOT NULL,
                        categoryName TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        unitPrice INTEGER NOT NULL,
                        coinDelta INTEGER NOT NULL,
                        balanceAfter INTEGER NOT NULL,
                        gameDay INTEGER NOT NULL,
                        gameTime TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("INSERT OR IGNORE INTO fertilizer_stock (fertilizerId, quantity) VALUES ('pupuk_dasar', 4)")
                db.execSQL("INSERT OR IGNORE INTO fertilizer_stock (fertilizerId, quantity) VALUES ('pupuk_organik', 2)")
                db.execSQL("INSERT OR IGNORE INTO tool_inventory (toolId, owned) VALUES ('cangkul_kayu', 1)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE farm_state ADD COLUMN playerLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN playerXp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN totalPlowed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN totalPlanted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN totalWatered INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN totalEarnedCoins INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN totalAnimalFed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN totalProductsCollected INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN tutorialCompleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN tutorialStep INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE farm_state ADD COLUMN activeVehicleId TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS farm_animals (
                        id TEXT NOT NULL PRIMARY KEY,
                        typeId TEXT NOT NULL,
                        level INTEGER NOT NULL,
                        health REAL NOT NULL,
                        hunger REAL NOT NULL,
                        productionProgress REAL NOT NULL,
                        homeX REAL NOT NULL,
                        homeZ REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS placed_buildings (
                        id TEXT NOT NULL PRIMARY KEY,
                        typeId TEXT NOT NULL,
                        slotId TEXT NOT NULL,
                        worldX REAL NOT NULL,
                        worldZ REAL NOT NULL,
                        level INTEGER NOT NULL,
                        productionProgress REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS owned_vehicles (
                        typeId TEXT NOT NULL PRIMARY KEY,
                        level INTEGER NOT NULL,
                        worldX REAL NOT NULL,
                        worldZ REAL NOT NULL,
                        headingDegY REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE TABLE IF NOT EXISTS mission_progress (missionName TEXT NOT NULL PRIMARY KEY, progress INTEGER NOT NULL, claimed INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS achievement_progress (achievementName TEXT NOT NULL PRIMARY KEY, progress INTEGER NOT NULL, claimed INTEGER NOT NULL)")
            }
        }

        @Volatile
        private var instance: FarmDatabase? = null

        fun getInstance(context: Context): FarmDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FarmDatabase::class.java,
                    "farming_world_3d.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
