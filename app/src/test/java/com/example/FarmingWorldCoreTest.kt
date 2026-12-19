package com.example

import com.example.core.math.RayMath
import com.example.data.repository.FarmRepository
import com.example.engine.camera.IsometricCameraState
import com.example.engine.world.WorldObjectCategory
import com.example.engine.world.WorldSceneRegistry
import com.example.gameplay.model.CropType
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.system.FarmingSystem
import com.example.rendering.input.WorldRayPicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmingWorldCoreTest {

    @Test
    fun worldRegistryContainsAllRequiredWorldElements() {
        val objs = WorldSceneRegistry.worldObjects
        assertTrue(objs.any { it.id == "farmhouse" && it.category == WorldObjectCategory.BUILDING })
        assertTrue(objs.any { it.id == "storage_shed" && it.category == WorldObjectCategory.BUILDING })
        assertEquals(6, objs.count { it.category == WorldObjectCategory.FARMLAND })
        assertTrue(objs.any { it.category == WorldObjectCategory.ROAD })
        assertTrue(objs.any { it.category == WorldObjectCategory.WATER })
        assertTrue(objs.any { it.id == "bridge_main" })
        assertTrue(objs.any { it.modelName.startsWith("tree_") })
        assertTrue(objs.any { it.modelName == "fence_segment" })
    }

    @Test
    fun allNineCropsHaveValidEconomics() {
        assertEquals(9, CropType.entries.size)
        for (crop in CropType.entries) {
            assertTrue("${crop.id} seedPrice", crop.seedPrice > 0)
            assertTrue("${crop.id} duration", crop.growDurationMinutes > 0f)
            assertTrue("${crop.id} waterNeed", crop.waterNeed in 1..3)
            assertTrue("${crop.id} yield", crop.harvestYield > 0)
            assertTrue("${crop.id} sellPrice", crop.sellPrice > 0)
        }
    }

    @Test
    fun fullFarmingLifecycleUpdatesSeedStockGrowthAndInventory() {
        var state = FarmRepository.createStarterSnapshot()
        val initialPadiSeeds = state.seedStock[CropType.PADI] ?: 0
        val initialPadiInv = state.harvestInventory[CropType.PADI] ?: 0

        // plot_0 starts EMPTY -> plow
        state = FarmingSystem.plowPlot(state, "plot_0").snapshot
        assertEquals(PlotStatus.PLOWED, state.plots.first { it.plotId == "plot_0" }.status)

        // plant PADI -> reduces seed stock by 1
        state = FarmingSystem.plantCrop(state, "plot_0", CropType.PADI).snapshot
        val planted = state.plots.first { it.plotId == "plot_0" }
        assertEquals(PlotStatus.PLANTED, planted.status)
        assertEquals(initialPadiSeeds - 1, state.seedStock[CropType.PADI])

        // water + fertilize -> moist and fertilized
        state = FarmingSystem.waterPlot(state, "plot_0").snapshot
        state = FarmingSystem.fertilizePlot(state, "plot_0").snapshot
        val fed = state.plots.first { it.plotId == "plot_0" }
        assertTrue(fed.moisture >= 0.9f)
        assertTrue(fed.fertilized)

        // advance game clock until harvest-ready
        repeat(4) {
            state = FarmingSystem.tickGameTime(state, 10f)
        }
        val ready = state.plots.first { it.plotId == "plot_0" }
        assertEquals(PlotStatus.READY_TO_HARVEST, ready.status)

        // harvest adds yield (+1 fertilized bonus) to inventory and resets plot
        state = FarmingSystem.harvestPlot(state, "plot_0").snapshot
        val afterHarvest = state.plots.first { it.plotId == "plot_0" }
        assertEquals(PlotStatus.EMPTY, afterHarvest.status)
        assertEquals(initialPadiInv + CropType.PADI.harvestYield + 1, state.harvestInventory[CropType.PADI])
    }

    @Test
    fun isometricCameraRayPickerHitsCenterTargetPlot() {
        val plot = WorldSceneRegistry.findById("plot_2")!!
        val cam = IsometricCameraState().focusOn(plot.worldPos.x, plot.worldPos.z)
        val picked = WorldRayPicker.pickObject(
            tapX = 640f,
            tapY = 360f,
            viewportWidth = 1280f,
            viewportHeight = 720f,
            camera = cam
        )
        assertNotNull(picked)
        assertEquals("plot_2", picked?.id)

        val ray = cam.screenPointToWorldRay(640f, 360f, 1280f, 720f)
        val groundHit = RayMath.intersectHorizontalPlane(ray, 0f)
        assertNotNull(groundHit)
        assertEquals(plot.worldPos.x, groundHit!!.x, 0.05f)
        assertEquals(plot.worldPos.z, groundHit.z, 0.05f)
    }

    @Test
    fun cameraPanAndZoomClampWithinBounds() {
        var cam = IsometricCameraState()
        cam = cam.zoomByScaleFactor(100f)
        assertEquals(cam.maxZoom, cam.zoom, 0.001f)
        cam = cam.zoomByScaleFactor(0.001f)
        assertEquals(cam.minZoom, cam.zoom, 0.001f)
        cam = cam.panByScreenDelta(99999f, 99999f, 1280f, 720f)
        assertTrue(cam.targetX in cam.minTargetX..cam.maxTargetX)
        assertTrue(cam.targetZ in cam.minTargetZ..cam.maxTargetZ)
    }
}
