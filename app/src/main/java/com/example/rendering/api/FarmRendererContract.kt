package com.example.rendering.api

import com.example.data.local.datastore.GameSettings
import com.example.engine.camera.IsometricCameraState
import com.example.gameplay.model.AnimalState
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.FarmingVisualEvent
import com.example.gameplay.model.PlacedBuilding
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.VehicleState
import com.example.gameplay.model.VehicleType

enum class AssetSource(val labelId: String) {
    GLB("Model GLB"),
    PLACEHOLDER("Placeholder 3D")
}

data class RenderSceneState(
    val camera: IsometricCameraState = IsometricCameraState(),
    val settings: GameSettings = GameSettings(),
    val selectedObjectId: String? = null,
    val plots: List<PlotState> = emptyList(),
    val buildings: List<PlacedBuilding> = emptyList(),
    val animals: List<AnimalState> = emptyList(),
    val vehicles: List<VehicleState> = emptyList(),
    val activeVehicleType: VehicleType? = null,
    val pendingBuildType: BuildingType? = null,
    val gameMinutesOfDay: Float = 480f,
    val latestVisualEvent: FarmingVisualEvent? = null
)

interface FarmWorldRendererListener {
    fun onObjectTapped(objectId: String?)
    fun onCameraChanged(camera: IsometricCameraState)
    fun onAssetSourcesResolved(sources: Map<String, AssetSource>)
    fun onRendererError(message: String)
    fun onRendererReady()
}
