package com.example.gameplay.model

enum class PlotStatus(val labelId: String) {
    EMPTY("Kosong"),
    PLOWED("Dibajak"),
    PLANTED("Ditanam"),
    GROWING("Tumbuh"),
    READY_TO_HARVEST("Siap Panen")
}

enum class GameSpeed(val multiplier: Float, val label: String) {
    PAUSED(0f, "Jeda"),
    NORMAL_1X(1f, "1×"),
    FAST_2X(2.5f, "2×"),
    TURBO_4X(6f, "4×")
}

enum class InventoryCategory(val labelId: String) {
    SEEDS("Benih"),
    HARVEST("Hasil Panen"),
    ANIMAL_PRODUCTS("Produk Hewan"),
    TOOLS("Peralatan")
}

enum class TransactionType(val labelId: String) {
    BUY("Beli"),
    SELL("Jual")
}

data class TransactionRecord(
    val id: Long = 0L,
    val type: TransactionType,
    val category: InventoryCategory,
    val itemName: String,
    val quantity: Int,
    val unitPrice: Int,
    val coinDelta: Int,
    val balanceAfter: Int,
    val gameDay: Int,
    val gameTime: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

enum class FertilizerType(
    val id: String,
    val displayName: String,
    val price: Int,
    val growthBoost: Float,
    val yieldBonus: Int,
    val accentHex: Long,
    val description: String
) {
    BASIC(
        id = "pupuk_dasar",
        displayName = "Pupuk Dasar",
        price = 25,
        growthBoost = 0.20f,
        yieldBonus = 1,
        accentHex = 0xFF6BA353,
        description = "+20% progres tumbuh & +1 bonus hasil panen."
    ),
    ORGANIC(
        id = "pupuk_organik",
        displayName = "Pupuk Organik",
        price = 55,
        growthBoost = 0.35f,
        yieldBonus = 1,
        accentHex = 0xFF3E8C44,
        description = "+35% progres tumbuh, mempercepat panen alami."
    ),
    SUPER(
        id = "pupuk_super",
        displayName = "Pupuk Super",
        price = 95,
        growthBoost = 0.55f,
        yieldBonus = 2,
        accentHex = 0xFFE5A21A,
        description = "+55% progres tumbuh & +2 bonus hasil panen!"
    );

    companion object {
        fun fromId(id: String?): FertilizerType? = entries.firstOrNull { it.id == id }
    }
}

enum class AnimalProductType(
    val id: String,
    val displayName: String,
    val sellPrice: Int,
    val accentHex: Long,
    val description: String
) {
    EGG(
        id = "telur_ayam",
        displayName = "Telur Ayam",
        sellPrice = 24,
        accentHex = 0xFFF2E2BE,
        description = "Hasil ternak ayam segar bernilai baik."
    ),
    MILK(
        id = "susu_sapi",
        displayName = "Susu Sapi",
        sellPrice = 42,
        accentHex = 0xFFE6F2FA,
        description = "Susu murni segar kualitas premium."
    ),
    WOOL(
        id = "wol_domba",
        displayName = "Wol Domba",
        sellPrice = 58,
        accentHex = 0xFFDAD4C8,
        description = "Serat wol lembut siap jual ke pasar."
    ),
    HONEY(
        id = "madu_lebah",
        displayName = "Madu Lebah",
        sellPrice = 75,
        accentHex = 0xFFECA826,
        description = "Madu hutan murni berharga tinggi."
    ),
    GOAT_MILK(
        id = "susu_kambing",
        displayName = "Susu Kambing",
        sellPrice = 48,
        accentHex = 0xFFF3EFE2,
        description = "Susu kambing kaya nutrisi dari peternakan."
    ),
    FLOUR(
        id = "tepung",
        displayName = "Tepung Gandum",
        sellPrice = 64,
        accentHex = 0xFFF0DFBC,
        description = "Hasil olahan Pabrik Tepung & Lumbung."
    ),
    CHEESE(
        id = "keju_susu",
        displayName = "Keju Premium",
        sellPrice = 115,
        accentHex = 0xFFF2C14E,
        description = "Produk bernilai tinggi dari Pabrik Susu."
    );

    companion object {
        fun fromId(id: String?): AnimalProductType? = entries.firstOrNull { it.id == id }
    }
}

enum class ToolItemType(
    val id: String,
    val displayName: String,
    val price: Int,
    val effectSummary: String,
    val accentHex: Long,
    val starterOwned: Boolean = false
) {
    WOODEN_HOE(
        id = "cangkul_kayu",
        displayName = "Cangkul Kayu",
        price = 0,
        effectSummary = "Alat dasar untuk membajak lahan.",
        accentHex = 0xFF8C5A32,
        starterOwned = true
    ),
    IRON_HOE(
        id = "cangkul_besi",
        displayName = "Cangkul Besi",
        price = 280,
        effectSummary = "Tanah bajakan langsung menyimpan 35% kelembapan.",
        accentHex = 0xFF5D6B78
    ),
    COPPER_CAN(
        id = "penyiram_tembaga",
        displayName = "Penyiram Tembaga",
        price = 360,
        effectSummary = "Air bertahan 30% lebih lama di setiap petak.",
        accentHex = 0xFFC46A3B
    ),
    GOLDEN_SICKLE(
        id = "sabit_emas",
        displayName = "Sabit Emas",
        price = 520,
        effectSummary = "Memberi +1 bonus hasil pada setiap panen.",
        accentHex = 0xFFE5A21A
    ),
    LARGE_BUCKET(
        id = "ember_besar",
        displayName = "Ember Air Besar",
        price = 440,
        effectSummary = "Menjaga kelembapan optimal lebih hemat energi.",
        accentHex = 0xFF2786B8
    );

    companion object {
        fun fromId(id: String?): ToolItemType? = entries.firstOrNull { it.id == id }
    }
}

/**
 * 9 jenis tanaman utama Farming World 3D.
 * growDurationMinutes diukur dalam menit waktu permainan (1x: 1 detik nyata = 1 menit game).
 */
enum class CropType(
    val id: String,
    val displayName: String,
    val seedPrice: Int,
    val growDurationMinutes: Float,
    val waterNeed: Int,
    val growthStages: Int,
    val harvestYield: Int,
    val sellPrice: Int,
    val accentHex: Long,
    val readyModelName: String,
    val shortNote: String
) {
    PADI(
        id = "padi",
        displayName = "Padi",
        seedPrice = 15,
        growDurationMinutes = 26f,
        waterNeed = 3,
        growthStages = 3,
        harvestYield = 4,
        sellPrice = 11,
        accentHex = 0xFFE6BE36,
        readyModelName = "crop_padi_ready",
        shortNote = "Hasil stabil, butuh air tinggi"
    ),
    JAGUNG(
        id = "jagung",
        displayName = "Jagung",
        seedPrice = 20,
        growDurationMinutes = 30f,
        waterNeed = 2,
        growthStages = 3,
        harvestYield = 3,
        sellPrice = 16,
        accentHex = 0xFFF5B82E,
        readyModelName = "crop_jagung_ready",
        shortNote = "Batang tinggi bernilai baik"
    ),
    GANDUM(
        id = "gandum",
        displayName = "Gandum",
        seedPrice = 12,
        growDurationMinutes = 20f,
        waterNeed = 1,
        growthStages = 3,
        harvestYield = 4,
        sellPrice = 9,
        accentHex = 0xFFD99E30,
        readyModelName = "crop_gandum_ready",
        shortNote = "Cepat panen & hemat air"
    ),
    TOMAT(
        id = "tomat",
        displayName = "Tomat",
        seedPrice = 24,
        growDurationMinutes = 32f,
        waterNeed = 2,
        growthStages = 3,
        harvestYield = 4,
        sellPrice = 15,
        accentHex = 0xFFD93829,
        readyModelName = "crop_tomat_ready",
        shortNote = "Buah segar favorit pasar"
    ),
    WORTEL(
        id = "wortel",
        displayName = "Wortel",
        seedPrice = 16,
        growDurationMinutes = 22f,
        waterNeed = 2,
        growthStages = 3,
        harvestYield = 3,
        sellPrice = 13,
        accentHex = 0xFFEB7424,
        readyModelName = "crop_wortel_ready",
        shortNote = "Ringkas dan cepat tumbuh"
    ),
    KENTANG(
        id = "kentang",
        displayName = "Kentang",
        seedPrice = 18,
        growDurationMinutes = 28f,
        waterNeed = 1,
        growthStages = 3,
        harvestYield = 5,
        sellPrice = 10,
        accentHex = 0xFFB08448,
        readyModelName = "crop_kentang_ready",
        shortNote = "Jumlah panen melimpah"
    ),
    CABAI(
        id = "cabai",
        displayName = "Cabai",
        seedPrice = 28,
        growDurationMinutes = 34f,
        waterNeed = 2,
        growthStages = 3,
        harvestYield = 4,
        sellPrice = 19,
        accentHex = 0xFFD62222,
        readyModelName = "crop_cabai_ready",
        shortNote = "Harga jual sangat tinggi"
    ),
    TERONG(
        id = "terong",
        displayName = "Terong",
        seedPrice = 26,
        growDurationMinutes = 36f,
        waterNeed = 3,
        growthStages = 3,
        harvestYield = 3,
        sellPrice = 23,
        accentHex = 0xFF6B2D8C,
        readyModelName = "crop_terong_ready",
        shortNote = "Untung tinggi per buah"
    ),
    STROBERI(
        id = "stroberi",
        displayName = "Stroberi",
        seedPrice = 35,
        growDurationMinutes = 40f,
        waterNeed = 3,
        growthStages = 3,
        harvestYield = 5,
        sellPrice = 21,
        accentHex = 0xFFD6284F,
        readyModelName = "crop_stroberi_ready",
        shortNote = "Tanaman premium bernilai emas"
    );

    companion object {
        fun fromId(id: String?): CropType? = entries.firstOrNull { it.id == id }
    }
}

data class PlotState(
    val plotId: String,
    val label: String,
    val gridX: Int,
    val gridZ: Int,
    val status: PlotStatus = PlotStatus.EMPTY,
    val cropType: CropType? = null,
    val growthProgress: Float = 0f,
    val moisture: Float = 0f,
    val wateredCount: Int = 0,
    val fertilized: Boolean = false,
    val yieldBonus: Int = 0
) {
    /** Tahap visual pertumbuhan 3D: 0 = tidak ada, 1 = ditanam, 2 = tumbuh, 3 = siap panen. */
    val visualStage: Int
        get() = when {
            cropType == null -> 0
            status == PlotStatus.READY_TO_HARVEST || growthProgress >= 1f -> 3
            status == PlotStatus.GROWING || growthProgress >= 0.35f -> 2
            else -> 1
        }
}

data class FarmSnapshot(
    val coins: Int = 5_000,
    val day: Int = 1,
    val gameMinutesOfDay: Float = 480f, // 08:00 pagi
    val totalHarvested: Int = 0,
    val plots: List<PlotState> = emptyList(),
    val seedStock: Map<CropType, Int> = emptyMap(),
    val fertilizerStock: Map<FertilizerType, Int> = emptyMap(),
    val harvestInventory: Map<CropType, Int> = emptyMap(),
    val animalProductInventory: Map<AnimalProductType, Int> = emptyMap(),
    val ownedTools: Set<ToolItemType> = setOf(ToolItemType.WOODEN_HOE),
    val transactions: List<TransactionRecord> = emptyList(),
    val animals: List<AnimalState> = emptyList(),
    val buildings: List<PlacedBuilding> = WorldExpansionRegistry.starterBuildings,
    val vehicles: List<VehicleState> = emptyList(),
    val activeVehicleType: VehicleType? = null,
    val missions: List<MissionProgress> = MissionId.entries.map { MissionProgress(it) },
    val achievements: List<AchievementProgress> = AchievementId.entries.map { AchievementProgress(it) },
    val stats: PlayerStats = PlayerStats()
) {
    val fertilizerCount: Int
        get() = fertilizerStock.values.sum()

    val formattedTime: String
        get() {
            val total = gameMinutesOfDay.toInt().coerceIn(0, 1439)
            val h = total / 60
            val m = total % 60
            return String.format("%02d:%02d", h, m)
        }
}

enum class FarmingEffectType {
    PLOW,
    PLANT,
    WATER,
    FERTILIZE,
    HARVEST
}

data class FarmingVisualEvent(
    val id: Long,
    val plotId: String,
    val type: FarmingEffectType
)

sealed class ActionFeedback {
    data class Success(val message: String) : ActionFeedback()
    data class Info(val message: String) : ActionFeedback()
    data class Error(val message: String) : ActionFeedback()
}

data class FarmingActionOutcome(
    val snapshot: FarmSnapshot,
    val feedback: ActionFeedback,
    val effectType: FarmingEffectType? = null,
    val newTransaction: TransactionRecord? = null
)
