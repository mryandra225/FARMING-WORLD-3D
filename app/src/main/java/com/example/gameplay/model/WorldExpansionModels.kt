package com.example.gameplay.model

import com.example.core.math.Aabb
import com.example.core.math.Vec3

enum class AnimalType(
    val id: String,
    val displayName: String,
    val price: Int,
    val productType: AnimalProductType,
    val produceMinutes: Float,
    val modelName: String,
    val accentHex: Long,
    val description: String
) {
    COW(
        id = "sapi",
        displayName = "Sapi",
        price = 420,
        productType = AnimalProductType.MILK,
        produceMinutes = 32f,
        modelName = "animal_cow",
        accentHex = 0xFFE6F2FA,
        description = "Menghasilkan Susu Sapi segar bernilai tinggi."
    ),
    CHICKEN(
        id = "ayam",
        displayName = "Ayam",
        price = 140,
        productType = AnimalProductType.EGG,
        produceMinutes = 18f,
        modelName = "animal_chicken",
        accentHex = 0xFFF2E2BE,
        description = "Menghasilkan Telur Ayam cepat dan hemat pakan."
    ),
    SHEEP(
        id = "domba",
        displayName = "Domba",
        price = 310,
        productType = AnimalProductType.WOOL,
        produceMinutes = 36f,
        modelName = "animal_sheep",
        accentHex = 0xFFDAD4C8,
        description = "Menghasilkan Wol Domba lembut berkualitas."
    ),
    GOAT(
        id = "kambing",
        displayName = "Kambing",
        price = 360,
        productType = AnimalProductType.GOAT_MILK,
        produceMinutes = 28f,
        modelName = "animal_goat",
        accentHex = 0xFFC8BCA6,
        description = "Menghasilkan Susu Kambing bernutrisi tinggi."
    );

    companion object {
        fun fromId(id: String?): AnimalType? = entries.firstOrNull { it.id == id }
    }
}

data class AnimalState(
    val id: String,
    val type: AnimalType,
    val level: Int = 1,
    val health: Float = 100f,
    val hunger: Float = 85f, // 100 = kenyang penuh, 0 = lapar
    val productionProgress: Float = 0f,
    val homeX: Float,
    val homeZ: Float
) {
    val productivity: Float
        get() {
            val h = (health / 100f).coerceIn(0.1f, 1f)
            val f = (hunger / 100f).coerceIn(0.1f, 1f)
            return h * f * (1f + (level - 1) * 0.25f)
        }

    val isProductReady: Boolean get() = productionProgress >= 1f
    val upgradeCost: Int get() = type.price / 2 + level * 110
}

enum class BuildingType(
    val id: String,
    val displayName: String,
    val price: Int,
    val modelName: String,
    val producesProduct: AnimalProductType?,
    val produceMinutes: Float,
    val accentHex: Long,
    val description: String,
    val starterOwned: Boolean = false
) {
    FARMHOUSE(
        id = "farmhouse",
        displayName = "Rumah Pertanian",
        price = 0,
        modelName = "farmhouse",
        producesProduct = null,
        produceMinutes = 0f,
        accentHex = 0xFFC44D2D,
        description = "Pusat pertanian tempat memantau progres & beristirahat.",
        starterOwned = true
    ),
    WAREHOUSE(
        id = "storage_shed",
        displayName = "Gudang",
        price = 0,
        modelName = "storage_shed",
        producesProduct = null,
        produceMinutes = 0f,
        accentHex = 0xFF9E2B22,
        description = "Menyimpan benih, hasil panen, pupuk, dan produk ternak.",
        starterOwned = true
    ),
    GRANARY(
        id = "granary",
        displayName = "Lumbung",
        price = 480,
        modelName = "granary",
        producesProduct = AnimalProductType.FLOUR,
        produceMinutes = 42f,
        accentHex = 0xFFD99E30,
        description = "Menyimpan cadangan pangan & mengolah Tepung dasar.",
        starterOwned = false
    ),
    CHICKEN_COOP(
        id = "chicken_coop",
        displayName = "Kandang Ayam",
        price = 340,
        modelName = "chicken_coop",
        producesProduct = AnimalProductType.EGG,
        produceMinutes = 24f,
        accentHex = 0xFFC44D2D,
        description = "Kandang ayam 3D yang rutin menghasilkan Telur Ayam.",
        starterOwned = false
    ),
    COW_BARN(
        id = "cow_barn",
        displayName = "Kandang Sapi",
        price = 620,
        modelName = "cow_barn",
        producesProduct = AnimalProductType.MILK,
        produceMinutes = 30f,
        accentHex = 0xFF9E2B22,
        description = "Kandang sapi luas yang rutin menghasilkan Susu Sapi.",
        starterOwned = false
    ),
    GREENHOUSE(
        id = "greenhouse",
        displayName = "Greenhouse",
        price = 780,
        modelName = "greenhouse",
        producesProduct = null,
        produceMinutes = 0f,
        accentHex = 0xFF2D8C7C,
        description = "Mempercepat pertumbuhan seluruh tanaman sebesar +25%/level.",
        starterOwned = false
    ),
    FLOUR_MILL(
        id = "flour_mill",
        displayName = "Pabrik Tepung",
        price = 920,
        modelName = "flour_mill",
        producesProduct = AnimalProductType.FLOUR,
        produceMinutes = 26f,
        accentHex = 0xFFE5A21A,
        description = "Kincir angin 3D yang memproduksi Tepung bernilai tinggi.",
        starterOwned = false
    ),
    DAIRY_FACTORY(
        id = "dairy_factory",
        displayName = "Pabrik Susu",
        price = 1150,
        modelName = "dairy_factory",
        producesProduct = AnimalProductType.CHEESE,
        produceMinutes = 34f,
        accentHex = 0xFF2786B8,
        description = "Mengolah susu segar menjadi Keju Premium berharga tinggi.",
        starterOwned = false
    );

    companion object {
        fun fromId(id: String?): BuildingType? = entries.firstOrNull { it.id == id }
    }
}

data class PlacedBuilding(
    val id: String,
    val type: BuildingType,
    val slotId: String,
    val worldX: Float,
    val worldZ: Float,
    val level: Int = 1,
    val productionProgress: Float = 0f
) {
    val isProductReady: Boolean get() = type.producesProduct != null && productionProgress >= 1f
    val upgradeCost: Int get() = (if (type.price > 0) type.price / 2 else 300) + level * 160
}

data class BuildSlot(
    val slotId: String,
    val label: String,
    val worldX: Float,
    val worldZ: Float,
    val footprint: Aabb
)

enum class VehicleType(
    val id: String,
    val displayName: String,
    val price: Int,
    val modelName: String,
    val roleLabel: String,
    val accentHex: Long,
    val description: String
) {
    TRACTOR(
        id = "tractor",
        displayName = "Traktor",
        price = 520,
        modelName = "vehicle_tractor",
        roleLabel = "Bajak & Tarik",
        accentHex = 0xFF2F7A3E,
        description = "Kendaraan serbaguna; mempercepat bajak lahan kosong."
    ),
    PLOW_MACHINE(
        id = "plow_machine",
        displayName = "Mesin Pembajak",
        price = 640,
        modelName = "vehicle_plow",
        roleLabel = "Bajak Massal",
        accentHex = 0xFFD95A2B,
        description = "Membajak seluruh petak kosong sekaligus dalam 1 aksi."
    ),
    PLANTER_MACHINE(
        id = "planter_machine",
        displayName = "Mesin Penanam",
        price = 720,
        modelName = "vehicle_planter",
        roleLabel = "Tanam Massal",
        accentHex = 0xFF2772B8,
        description = "Menanam benih terpilih ke seluruh petak yang sudah dibajak."
    ),
    SPRAYER_MACHINE(
        id = "sprayer_machine",
        displayName = "Mesin Penyiram",
        price = 680,
        modelName = "vehicle_sprayer",
        roleLabel = "Siram Massal",
        accentHex = 0xFF2CA0D9,
        description = "Menyiram seluruh 6 petak lahan hingga kelembapan 100%."
    ),
    COMBINE_HARVESTER(
        id = "combine_harvester",
        displayName = "Combine Harvester",
        price = 1280,
        modelName = "vehicle_harvester",
        roleLabel = "Panen Massal",
        accentHex = 0xFFC43326,
        description = "Memanen seluruh petak siap panen dengan bonus +1 hasil!"
    ),
    CARGO_TRUCK(
        id = "cargo_truck",
        displayName = "Truk Pengangkut",
        price = 980,
        modelName = "vehicle_truck",
        roleLabel = "Jual Bonus +15%",
        accentHex = 0xFFE5A21A,
        description = "Mengantar seluruh hasil panen ke pasar dengan bonus harga +15%."
    );

    companion object {
        fun fromId(id: String?): VehicleType? = entries.firstOrNull { it.id == id }
    }
}

data class VehicleState(
    val type: VehicleType,
    val level: Int = 1,
    val worldX: Float = 1.6f,
    val worldZ: Float = -0.45f,
    val headingDegY: Float = 0f,
    val isMoving: Boolean = false
) {
    val upgradeCost: Int get() = type.price / 2 + level * 180
}

enum class MissionId(
    val title: String,
    val targetCount: Int,
    val rewardCoins: Int,
    val rewardXp: Int
) {
    PLOW_3("Bajak 3 Petak Lahan", 3, 180, 50),
    PLANT_3("Tanam 3 Benih Tanaman", 3, 220, 60),
    WATER_4("Siram Tanaman 4 Kali", 4, 200, 55),
    HARVEST_2("Panen Tanaman 2 Kali", 2, 320, 85),
    FEED_ANIMAL_2("Beri Makan Hewan 2 Kali", 2, 240, 65),
    SELL_ITEM_1("Jual Produk di Pasar", 1, 260, 70);

    companion object {
        fun fromName(name: String?): MissionId? = entries.firstOrNull { it.name == name }
    }
}

data class MissionProgress(
    val mission: MissionId,
    val progress: Int = 0,
    val claimed: Boolean = false
) {
    val isComplete: Boolean get() = progress >= mission.targetCount
}

enum class AchievementId(
    val title: String,
    val description: String,
    val targetCount: Int,
    val rewardCoins: Int,
    val rewardXp: Int
) {
    FIRST_HARVEST("Panen Pertama", "Panen minimal 5 unit tanaman.", 5, 250, 80),
    MASTER_FARMER("Petani Andal", "Kumpulkan 25 unit hasil panen.", 25, 650, 180),
    BUILDER("Pembangun Desa", "Miliki minimal 4 bangunan di pertanian.", 4, 500, 150),
    RANCHER("Peternak Sukses", "Pelihara minimal 4 hewan ternak.", 4, 480, 140),
    MECHANIC("Operator Modern", "Miliki minimal 2 kendaraan pertanian.", 2, 600, 160),
    TRADER("Pedagang Kaya", "Raih saldo 8.000 Coins.", 8000, 750, 220);

    companion object {
        fun fromName(name: String?): AchievementId? = entries.firstOrNull { it.name == name }
    }
}

data class AchievementProgress(
    val achievement: AchievementId,
    val progress: Int = 0,
    val claimed: Boolean = false
) {
    val isComplete: Boolean get() = progress >= achievement.targetCount
}

data class PlayerStats(
    val level: Int = 1,
    val xp: Int = 0,
    val totalPlowed: Int = 0,
    val totalPlanted: Int = 0,
    val totalWatered: Int = 0,
    val totalHarvested: Int = 0,
    val totalEarnedCoins: Int = 0,
    val totalAnimalFed: Int = 0,
    val totalProductsCollected: Int = 0,
    val tutorialCompleted: Boolean = false,
    val tutorialStep: Int = 0
) {
    val xpToNextLevel: Int get() = 120 + (level - 1) * 90
}

object WorldExpansionRegistry {
    val buildSlots: List<BuildSlot> = listOf(
        BuildSlot("slot_north_e", "Lahan Utara Timur", 2.95f, -3.25f, Aabb.fromCenterAndSize(2.95f, 0f, -3.25f, 2.35f, 2.5f, 1.95f)),
        BuildSlot("slot_west_n", "Lahan Barat Utara", -5.2f, -2.5f, Aabb.fromCenterAndSize(-5.2f, 0f, -2.5f, 2.25f, 2.5f, 1.95f)),
        BuildSlot("slot_south_w", "Lahan Selatan Barat", -3.0f, 5.2f, Aabb.fromCenterAndSize(-3.0f, 0f, 5.2f, 2.30f, 2.5f, 1.95f)),
        BuildSlot("slot_south_m", "Lahan Selatan Tengah", 0.2f, 5.2f, Aabb.fromCenterAndSize(0.2f, 0f, 5.2f, 2.30f, 2.5f, 1.95f)),
        BuildSlot("slot_south_e", "Lahan Selatan Timur", 2.95f, 4.9f, Aabb.fromCenterAndSize(2.95f, 0f, 4.9f, 2.25f, 2.5f, 1.95f)),
        BuildSlot("slot_east_river", "Tepi Sungai Timur", 6.1f, -0.5f, Aabb.fromCenterAndSize(6.1f, 0f, -0.5f, 2.25f, 2.5f, 1.95f))
    )

    val starterBuildings: List<PlacedBuilding> = listOf(
        PlacedBuilding("bld_farmhouse", BuildingType.FARMHOUSE, "fixed_farmhouse", -3.3f, -2.5f, level = 1),
        PlacedBuilding("bld_warehouse", BuildingType.WAREHOUSE, "fixed_warehouse", 0.7f, -2.7f, level = 1)
    )
}
