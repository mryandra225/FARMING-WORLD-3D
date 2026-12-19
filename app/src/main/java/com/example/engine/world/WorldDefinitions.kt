package com.example.engine.world

import com.example.core.math.Aabb
import com.example.core.math.GridCoord
import com.example.core.math.Vec3

enum class WorldObjectCategory(val labelId: String) {
    BUILDING("Bangunan"),
    FARMLAND("Lahan Pertanian"),
    ROAD("Jalan Tanah"),
    NATURE("Alam"),
    STRUCTURE("Struktur"),
    WATER("Perairan")
}

data class WorldObjectSpec(
    val id: String,
    val displayName: String,
    val category: WorldObjectCategory,
    val modelName: String,
    val gridCoord: GridCoord,
    val worldPos: Vec3,
    val rotationDegY: Float = 0f,
    val scale: Vec3 = Vec3(1f, 1f, 1f),
    val footprintX: Int = 1,
    val footprintZ: Int = 1,
    val hitBox: Aabb,
    val pickable: Boolean = true,
    val plotId: String? = null,
    val description: String = "",
    val fallbackColorRgba: FloatArray = floatArrayOf(0.55f, 0.52f, 0.45f, 1f),
    val swayPhase: Float = 0f,
    val isWater: Boolean = false
)

object WorldSceneRegistry {
    const val TILE_SIZE = 1.6f
    const val WORLD_HALF_WIDTH = 7.4f
    const val WORLD_HALF_DEPTH = 6.2f

    /** Plot IDs for the 6 agricultural plots */
    val FARM_PLOT_IDS: List<String> = (0..5).map { "plot_$it" }

    val worldObjects: List<WorldObjectSpec> by lazy { buildWorldObjects() }

    fun findById(id: String?): WorldObjectSpec? =
        if (id == null) null else worldObjects.firstOrNull { it.id == id }

    fun findByPlotId(plotId: String?): WorldObjectSpec? =
        if (plotId == null) null else worldObjects.firstOrNull { it.plotId == plotId }

    private fun buildWorldObjects(): List<WorldObjectSpec> {
        val list = mutableListOf<WorldObjectSpec>()

        // 1. Rumah Pertanian 3D
        list += WorldObjectSpec(
            id = "farmhouse",
            displayName = "Rumah Pertanian",
            category = WorldObjectCategory.BUILDING,
            modelName = "farmhouse",
            gridCoord = GridCoord(-2, -2),
            worldPos = Vec3(-3.3f, 0f, -2.5f),
            rotationDegY = 0f,
            scale = Vec3(1.05f, 1.05f, 1.05f),
            footprintX = 2,
            footprintZ = 2,
            hitBox = Aabb.fromCenterAndSize(-3.3f, 0f, -2.5f, 2.9f, 2.8f, 2.7f),
            description = "Tempat tinggal utama di area pertanian dengan atap terakota dan beranda kayu.",
            fallbackColorRgba = floatArrayOf(0.84f, 0.72f, 0.58f, 1f)
        )

        // 2. Gudang Kecil 3D
        list += WorldObjectSpec(
            id = "storage_shed",
            displayName = "Gudang Kecil",
            category = WorldObjectCategory.BUILDING,
            modelName = "storage_shed",
            gridCoord = GridCoord(1, -2),
            worldPos = Vec3(0.7f, 0f, -2.7f),
            rotationDegY = 0f,
            scale = Vec3(1.0f, 1.0f, 1.0f),
            footprintX = 2,
            footprintZ = 1,
            hitBox = Aabb.fromCenterAndSize(0.7f, 0f, -2.7f, 2.3f, 2.3f, 1.9f),
            description = "Ketuk untuk membuka inventaris hasil panen, stok benih, dan pupuk.",
            fallbackColorRgba = floatArrayOf(0.60f, 0.16f, 0.12f, 1f)
        )

        // 3. Enam (6) Petak Lahan Pertanian (grid 3 x 2)
        val plotCoords = listOf(
            GridCoord(-2, 1) to Vec3(-3.1f, 0f, 1.4f),
            GridCoord(-1, 1) to Vec3(-1.2f, 0f, 1.4f),
            GridCoord(0, 1) to Vec3(0.7f, 0f, 1.4f),
            GridCoord(-2, 2) to Vec3(-3.1f, 0f, 3.3f),
            GridCoord(-1, 2) to Vec3(-1.2f, 0f, 3.3f),
            GridCoord(0, 2) to Vec3(0.7f, 0f, 3.3f)
        )
        plotCoords.forEachIndexed { idx, (grid, pos) ->
            val pId = "plot_$idx"
            list += WorldObjectSpec(
                id = pId,
                displayName = "Petak Lahan ${idx + 1}",
                category = WorldObjectCategory.FARMLAND,
                modelName = "farm_plot_empty",
                gridCoord = grid,
                worldPos = pos,
                footprintX = 1,
                footprintZ = 1,
                hitBox = Aabb.fromCenterAndSize(pos.x, 0f, pos.z, 1.72f, 0.95f, 1.72f),
                plotId = pId,
                description = "Petak tanah subur siap dibajak, ditanami, disiram, dan dipanen.",
                fallbackColorRgba = floatArrayOf(0.36f, 0.24f, 0.12f, 1f)
            )
        }

        // 4. Jalan Tanah penghubung rumah, gudang, lahan, dan jembatan sungai
        val roadPositions = listOf(
            Triple(-3.1f, -0.45f, GridCoord(-2, 0)),
            Triple(-1.55f, -0.45f, GridCoord(-1, 0)),
            Triple(0.0f, -0.45f, GridCoord(0, 0)),
            Triple(1.55f, -0.45f, GridCoord(1, 0)),
            Triple(3.0f, -0.45f, GridCoord(2, 0)),
            Triple(2.6f, 1.1f, GridCoord(2, 1)),
            Triple(2.6f, 2.65f, GridCoord(2, 2))
        )
        roadPositions.forEachIndexed { i, (x, z, gc) ->
            list += WorldObjectSpec(
                id = "road_$i",
                displayName = "Jalan Tanah",
                category = WorldObjectCategory.ROAD,
                modelName = "dirt_road_tile",
                gridCoord = gc,
                worldPos = Vec3(x, 0f, z),
                hitBox = Aabb.fromCenterAndSize(x, 0f, z, 1.52f, 0.18f, 1.52f),
                description = "Jalur utama yang menghubungkan bangunan dan petak lahan.",
                fallbackColorRgba = floatArrayOf(0.56f, 0.40f, 0.22f, 1f)
            )
        }

        // 5. Sungai di sisi timur
        val riverZ = listOf(-4.8f, -3.2f, -1.6f, 0.0f, 1.6f, 3.2f, 4.8f)
        riverZ.forEachIndexed { i, z ->
            list += WorldObjectSpec(
                id = "river_$i",
                displayName = "Sungai Jernih",
                category = WorldObjectCategory.WATER,
                modelName = "river_tile",
                gridCoord = GridCoord(3, i - 3),
                worldPos = Vec3(4.5f, 0f, z),
                hitBox = Aabb.fromCenterAndSize(4.5f, -0.05f, z, 1.65f, 0.22f, 1.60f),
                description = "Aliran sungai alami yang mengairi tepi pertanian.",
                fallbackColorRgba = floatArrayOf(0.16f, 0.56f, 0.78f, 1f),
                isWater = true,
                swayPhase = i * 0.75f
            )
        }

        // 6. Jembatan kayu menyeberangi sungai
        list += WorldObjectSpec(
            id = "bridge_main",
            displayName = "Jembatan Kayu",
            category = WorldObjectCategory.STRUCTURE,
            modelName = "bridge",
            gridCoord = GridCoord(3, 0),
            worldPos = Vec3(4.5f, 0.02f, -0.45f),
            hitBox = Aabb.fromCenterAndSize(4.5f, 0f, -0.45f, 2.2f, 0.75f, 1.45f),
            description = "Jembatan kecil penghubung sisi barat dan timur sungai.",
            fallbackColorRgba = floatArrayOf(0.55f, 0.36f, 0.18f, 1f)
        )

        // 7. Pepohonan (Broadleaf & Pine)
        data class TreeSeed(val x: Float, val z: Float, val pine: Boolean, val s: Float, val phase: Float)
        val trees = listOf(
            TreeSeed(-5.6f, -4.0f, false, 1.15f, 0.2f),
            TreeSeed(-5.8f, -1.3f, true, 1.05f, 1.1f),
            TreeSeed(-5.6f, 1.7f, false, 0.96f, 2.4f),
            TreeSeed(-5.3f, 4.3f, true, 1.12f, 0.8f),
            TreeSeed(-1.7f, -4.5f, true, 1.08f, 1.8f),
            TreeSeed(2.7f, -4.1f, false, 1.05f, 3.0f),
            TreeSeed(6.2f, -3.5f, false, 1.10f, 0.5f),
            TreeSeed(6.3f, 2.2f, true, 1.00f, 2.1f),
            TreeSeed(6.0f, 4.2f, false, 0.92f, 1.4f),
            TreeSeed(2.4f, 4.4f, false, 0.90f, 2.9f)
        )
        trees.forEachIndexed { i, t ->
            list += WorldObjectSpec(
                id = "tree_$i",
                displayName = if (t.pine) "Pohon Cemara" else "Pohon Rindang",
                category = WorldObjectCategory.NATURE,
                modelName = if (t.pine) "tree_pine" else "tree_broadleaf",
                gridCoord = GridCoord((t.x / TILE_SIZE).toInt(), (t.z / TILE_SIZE).toInt()),
                worldPos = Vec3(t.x, 0f, t.z),
                rotationDegY = (i * 47f) % 360f,
                scale = Vec3(t.s, t.s, t.s),
                hitBox = Aabb.fromCenterAndSize(t.x, 0f, t.z, 1.1f * t.s, 2.1f * t.s, 1.1f * t.s),
                description = "Pepohonan peneduh alami di sekeliling lahan pertanian.",
                fallbackColorRgba = floatArrayOf(0.20f, 0.50f, 0.16f, 1f),
                swayPhase = t.phase
            )
        }

        // 8. Pagar kayu di sekitar pekarangan
        data class FenceSeed(val x: Float, val z: Float, val yaw: Float)
        val fences = listOf(
            FenceSeed(-4.2f, 4.65f, 0f),
            FenceSeed(-2.6f, 4.65f, 0f),
            FenceSeed(-1.0f, 4.65f, 0f),
            FenceSeed(0.6f, 4.65f, 0f),
            FenceSeed(-4.45f, 3.65f, 90f),
            FenceSeed(-4.45f, 2.05f, 90f),
            FenceSeed(-4.45f, 0.45f, 90f),
            FenceSeed(2.45f, -2.5f, 90f),
            FenceSeed(2.45f, -1.5f, 90f)
        )
        fences.forEachIndexed { i, f ->
            val isSide = f.yaw != 0f
            val sx = if (isSide) 0.25f else 1.56f
            val sz = if (isSide) 1.56f else 0.25f
            list += WorldObjectSpec(
                id = "fence_$i",
                displayName = "Pagar Kayu",
                category = WorldObjectCategory.STRUCTURE,
                modelName = "fence_segment",
                gridCoord = GridCoord((f.x / TILE_SIZE).toInt(), (f.z / TILE_SIZE).toInt()),
                worldPos = Vec3(f.x, 0f, f.z),
                rotationDegY = f.yaw,
                hitBox = Aabb.fromCenterAndSize(f.x, 0f, f.z, sx, 0.72f, sz),
                description = "Pagar pembatas kayu untuk menjaga area lahan tetap rapi.",
                fallbackColorRgba = floatArrayOf(0.55f, 0.36f, 0.18f, 1f)
            )
        }

        // 9. Batu dekoratif di pinggir sungai
        val rocks = listOf(
            Vec3(3.4f, 0f, -2.2f),
            Vec3(3.3f, 0f, 2.9f),
            Vec3(5.65f, 0f, -1.5f),
            Vec3(5.65f, 0f, 1.3f)
        )
        rocks.forEachIndexed { i, r ->
            list += WorldObjectSpec(
                id = "rock_$i",
                displayName = "Batu Sungai",
                category = WorldObjectCategory.NATURE,
                modelName = "rock_cluster",
                gridCoord = GridCoord((r.x / TILE_SIZE).toInt(), (r.z / TILE_SIZE).toInt()),
                worldPos = Vec3(r.x, 0f, r.z),
                rotationDegY = i * 73f,
                scale = Vec3(0.85f, 0.85f, 0.85f),
                hitBox = Aabb.fromCenterAndSize(r.x, 0f, r.z, 0.75f, 0.45f, 0.75f),
                description = "Gugusan batu alami di tepi aliran sungai.",
                fallbackColorRgba = floatArrayOf(0.45f, 0.44f, 0.40f, 1f)
            )
        }

        return list
    }
}
