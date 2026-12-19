package com.example.rendering.input

import com.example.core.math.RayMath
import com.example.engine.camera.IsometricCameraState
import com.example.engine.world.WorldObjectCategory
import com.example.engine.world.WorldObjectSpec
import com.example.engine.world.WorldSceneRegistry

import com.example.gameplay.model.BuildSlot
import com.example.gameplay.model.WorldExpansionRegistry

/**
 * Analytic orthographic ray-AABB picker for selecting 3D world objects via touch.
 */
object WorldRayPicker {
    fun pickBuildSlot(
        tapX: Float,
        tapY: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        camera: IsometricCameraState,
        slots: List<BuildSlot> = WorldExpansionRegistry.buildSlots
    ): BuildSlot? {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return null
        val ray = camera.screenPointToWorldRay(tapX, tapY, viewportWidth, viewportHeight)
        var best: BuildSlot? = null
        var bestT = Float.POSITIVE_INFINITY
        for (slot in slots) {
            val t = RayMath.intersectAabb(ray, slot.footprint) ?: continue
            if (t < bestT) {
                bestT = t
                best = slot
            }
        }
        return best
    }

    fun pickObject(
        tapX: Float,
        tapY: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        camera: IsometricCameraState,
        objects: List<WorldObjectSpec> = WorldSceneRegistry.worldObjects
    ): WorldObjectSpec? {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return null
        val ray = camera.screenPointToWorldRay(tapX, tapY, viewportWidth, viewportHeight)

        var bestObj: WorldObjectSpec? = null
        var bestScore = Float.POSITIVE_INFINITY

        for (obj in objects) {
            if (!obj.pickable) continue
            val t = RayMath.intersectAabb(ray, obj.hitBox) ?: continue

            // Slight priority bias so interactive plots and buildings remain easy to tap
            // even near decorative roads, fences, or river edges.
            val categoryBias = when (obj.category) {
                WorldObjectCategory.FARMLAND -> -2.2f
                WorldObjectCategory.BUILDING -> -1.4f
                WorldObjectCategory.STRUCTURE -> -0.6f
                WorldObjectCategory.NATURE -> 0.2f
                WorldObjectCategory.ROAD -> 0.9f
                WorldObjectCategory.WATER -> 1.1f
            }
            val score = t + categoryBias
            if (score < bestScore) {
                bestScore = score
                bestObj = obj
            }
        }
        return bestObj
    }
}
