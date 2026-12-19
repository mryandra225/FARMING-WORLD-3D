package com.example.ui.viewmodel

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.backup.BackupResult
import com.example.data.local.backup.RestoreResult
import com.example.data.local.datastore.GameSettings
import com.example.data.local.datastore.GraphicsQuality
import com.example.data.repository.FarmRepository
import com.example.engine.camera.IsometricCameraState
import com.example.engine.world.WorldObjectSpec
import com.example.engine.world.WorldSceneRegistry
import com.example.gameplay.model.AchievementId
import com.example.gameplay.model.ActionFeedback
import com.example.gameplay.model.AnimalProductType
import com.example.gameplay.model.AnimalType
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmSnapshot
import com.example.gameplay.model.FarmingActionOutcome
import com.example.gameplay.model.FarmingVisualEvent
import com.example.gameplay.model.FertilizerType
import com.example.gameplay.model.GameSpeed
import com.example.gameplay.model.MissionId
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.ToolItemType
import com.example.gameplay.model.VehicleType
import com.example.gameplay.system.EconomySystem
import com.example.gameplay.system.FarmingSystem
import com.example.gameplay.system.WorldExpansionSystem
import com.example.rendering.api.AssetSource
import com.example.rendering.api.FarmWorldRendererListener
import com.example.rendering.api.RenderSceneState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveModal {
    NONE,
    SEED_SELECTOR,
    ECONOMY_HUB,
    FARM_OPERATIONS,
    SETTINGS,
    PAUSE,
    CONFIRM_NEW_GAME
}

data class ToastNotice(
    val id: Long,
    val message: String,
    val isError: Boolean = false
)

data class FarmGameUiState(
    val inWorld: Boolean = false,
    val hasExistingSave: Boolean = false,
    val isReady: Boolean = false,
    val rendererError: String? = null,
    val farm: FarmSnapshot = FarmRepository.createStarterSnapshot(),
    val settings: GameSettings = GameSettings(),
    val camera: IsometricCameraState = IsometricCameraState(),
    val gameSpeed: GameSpeed = GameSpeed.NORMAL_1X,
    val selectedObjectId: String? = "plot_1",
    val selectedSeedForPlanting: CropType = CropType.PADI,
    val pendingBuildType: BuildingType? = null,
    val activeModal: ActiveModal = ActiveModal.NONE,
    val assetSources: Map<String, AssetSource> = emptyMap(),
    val latestVisualEvent: FarmingVisualEvent? = null,
    val toast: ToastNotice? = null
) {
    val selectedObject: WorldObjectSpec?
        get() = WorldSceneRegistry.findById(selectedObjectId)

    val selectedPlot: PlotState?
        get() {
            val plotId = selectedObject?.plotId ?: return null
            return farm.plots.firstOrNull { it.plotId == plotId }
        }

    val renderSceneState: RenderSceneState
        get() = RenderSceneState(
            camera = camera,
            settings = settings,
            selectedObjectId = if (inWorld && pendingBuildType == null) selectedObjectId else null,
            plots = farm.plots,
            buildings = farm.buildings,
            animals = farm.animals,
            vehicles = farm.vehicles,
            activeVehicleType = farm.activeVehicleType,
            pendingBuildType = if (inWorld) pendingBuildType else null,
            gameMinutesOfDay = farm.gameMinutesOfDay,
            latestVisualEvent = latestVisualEvent
        )
}

class FarmGameViewModel(
    private val repository: FarmRepository
) : ViewModel(), FarmWorldRendererListener {

    private val _uiState = MutableStateFlow(FarmGameUiState())
    val uiState: StateFlow<FarmGameUiState> = _uiState.asStateFlow()

    private var eventSeq = 1L
    private var toastSeq = 1L
    private var ticksSinceSave = 0
    private var lastTxElapsedMs = 0L
    private val txCooldownMs = 280L

    private val toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 22)
    } catch (_: Throwable) {
        null
    }

    init {
        viewModelScope.launch {
            val savedExists = repository.hasSavedGame()
            repository.ensureInitialized()
            val savedFarm = repository.farmSnapshotFlow.first()
            _uiState.update { it.copy(farm = savedFarm, hasExistingSave = savedExists) }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { savedSettings ->
                _uiState.update { it.copy(settings = savedSettings) }
            }
        }
        startGameClockLoop()
    }

    private fun startGameClockLoop() {
        viewModelScope.launch {
            val tickMs = 250L
            while (true) {
                delay(tickMs)
                val current = _uiState.value
                if (!current.inWorld || current.gameSpeed == GameSpeed.PAUSED ||
                    current.activeModal == ActiveModal.SETTINGS || current.activeModal == ActiveModal.PAUSE
                ) continue

                val deltaMinutes = (tickMs / 1000f) * current.gameSpeed.multiplier
                val nextFarm = WorldExpansionSystem.tickWorldSystems(current.farm, deltaMinutes)
                _uiState.update { it.copy(farm = nextFarm) }
                ticksSinceSave++
                if (ticksSinceSave >= 24) {
                    ticksSinceSave = 0
                    repository.saveSnapshot(nextFarm)
                }
            }
        }
    }

    private fun canExecuteTransaction(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTxElapsedMs < txCooldownMs) return false
        lastTxElapsedMs = now
        return true
    }

    private fun playFeedbackTone(isError: Boolean) {
        if (!_uiState.value.settings.soundEnabled) return
        try {
            toneGen?.startTone(if (isError) ToneGenerator.TONE_PROP_NACK else ToneGenerator.TONE_PROP_BEEP, 75)
        } catch (_: Throwable) {
            // Audio hardware optional
        }
    }

    // ---- Navigation & Modals ----
    fun enterWorld() = _uiState.update { it.copy(inWorld = true, activeModal = ActiveModal.NONE) }
    fun backToMenu() {
        persistCurrentFarm()
        _uiState.update { it.copy(inWorld = false, activeModal = ActiveModal.NONE, pendingBuildType = null) }
    }
    fun openModal(modal: ActiveModal) = _uiState.update { it.copy(activeModal = modal) }
    fun closeModal() = _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
    fun setGameSpeed(speed: GameSpeed) = _uiState.update { it.copy(gameSpeed = speed) }
    fun resetCamera() = _uiState.update { it.copy(camera = IsometricCameraState()) }
    fun zoomIn() = _uiState.update { it.copy(camera = it.camera.zoomByScaleFactor(1.25f)) }
    fun zoomOut() = _uiState.update { it.copy(camera = it.camera.zoomByScaleFactor(0.8f)) }
    fun clearSelection() = _uiState.update { it.copy(selectedObjectId = null) }
    fun selectCropSeed(crop: CropType) = _uiState.update { it.copy(selectedSeedForPlanting = crop) }
    fun dismissToast() = _uiState.update { it.copy(toast = null) }

    fun advanceTutorial() {
        _uiState.update { st ->
            val curStep = st.farm.stats.tutorialStep
            val nextStats = if (curStep >= 2) st.farm.stats.copy(tutorialCompleted = true, tutorialStep = 3)
            else st.farm.stats.copy(tutorialStep = curStep + 1)
            st.copy(farm = st.farm.copy(stats = nextStats))
        }
        persistCurrentFarm()
    }

    fun dismissTutorial() {
        _uiState.update { st ->
            st.copy(farm = st.farm.copy(stats = st.farm.stats.copy(tutorialCompleted = true)))
        }
        persistCurrentFarm()
    }

    // ---- Farming Actions ----
    fun plowSelectedPlot() {
        val plotId = _uiState.value.selectedPlot?.plotId ?: return
        var outcome = FarmingSystem.plowPlot(_uiState.value.farm, plotId)
        if (outcome.feedback is ActionFeedback.Success) {
            val st = WorldExpansionSystem.incrementMission(
                outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats.copy(totalPlowed = outcome.snapshot.stats.totalPlowed + 1), 12)),
                MissionId.PLOW_3
            )
            outcome = outcome.copy(snapshot = st)
        }
        applyOutcome(outcome, plotId)
    }

    fun plantSelectedCrop(crop: CropType = _uiState.value.selectedSeedForPlanting) {
        val plotId = _uiState.value.selectedPlot?.plotId ?: return
        var outcome = FarmingSystem.plantCrop(_uiState.value.farm, plotId, crop)
        if (outcome.feedback is ActionFeedback.Success) {
            val st = WorldExpansionSystem.incrementMission(
                outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats.copy(totalPlanted = outcome.snapshot.stats.totalPlanted + 1), 15)),
                MissionId.PLANT_3
            )
            outcome = outcome.copy(snapshot = st)
            _uiState.update { it.copy(selectedSeedForPlanting = crop, activeModal = ActiveModal.NONE) }
        }
        applyOutcome(outcome, plotId)
    }

    fun waterSelectedPlot() {
        val plotId = _uiState.value.selectedPlot?.plotId ?: return
        var outcome = FarmingSystem.waterPlot(_uiState.value.farm, plotId)
        if (outcome.feedback is ActionFeedback.Success) {
            val st = WorldExpansionSystem.incrementMission(
                outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats.copy(totalWatered = outcome.snapshot.stats.totalWatered + 1), 10)),
                MissionId.WATER_4
            )
            outcome = outcome.copy(snapshot = st)
        }
        applyOutcome(outcome, plotId)
    }

    fun fertilizeSelectedPlot(preferred: FertilizerType? = null) {
        val plotId = _uiState.value.selectedPlot?.plotId ?: return
        var outcome = FarmingSystem.fertilizePlot(_uiState.value.farm, plotId, preferred)
        if (outcome.feedback is ActionFeedback.Success) {
            outcome = outcome.copy(snapshot = outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats, 18)))
        }
        applyOutcome(outcome, plotId)
    }

    fun harvestSelectedPlot() {
        val plotId = _uiState.value.selectedPlot?.plotId ?: return
        var outcome = FarmingSystem.harvestPlot(_uiState.value.farm, plotId)
        if (outcome.feedback is ActionFeedback.Success) {
            val st = WorldExpansionSystem.syncProgress(
                WorldExpansionSystem.incrementMission(
                    outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats.copy(totalHarvested = outcome.snapshot.totalHarvested), 25)),
                    MissionId.HARVEST_2
                )
            )
            outcome = outcome.copy(snapshot = st)
        }
        applyOutcome(outcome, plotId)
    }

    // ---- Economy & Inventory Actions (Debounced against double-tap) ----
    fun buySeed(crop: CropType, quantity: Int = 1) {
        if (!canExecuteTransaction()) return
        applyOutcome(EconomySystem.buySeed(_uiState.value.farm, crop, quantity), null)
    }

    fun buyFertilizer(type: FertilizerType, quantity: Int = 1) {
        if (!canExecuteTransaction()) return
        applyOutcome(EconomySystem.buyFertilizer(_uiState.value.farm, type, quantity), null)
    }

    fun buyTool(tool: ToolItemType) {
        if (!canExecuteTransaction()) return
        applyOutcome(EconomySystem.buyTool(_uiState.value.farm, tool), null)
    }

    fun sellHarvest(crop: CropType, quantity: Int) {
        if (!canExecuteTransaction()) return
        var outcome = EconomySystem.sellHarvest(_uiState.value.farm, crop, quantity)
        if (outcome.feedback is ActionFeedback.Success) {
            val earned = outcome.newTransaction?.coinDelta ?: 0
            val st = WorldExpansionSystem.syncProgress(
                WorldExpansionSystem.incrementMission(
                    outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats.copy(totalEarnedCoins = outcome.snapshot.stats.totalEarnedCoins + earned), 15)),
                    MissionId.SELL_ITEM_1
                )
            )
            outcome = outcome.copy(snapshot = st)
        }
        applyOutcome(outcome, null)
    }

    fun sellAnimalProduct(product: AnimalProductType, quantity: Int) {
        if (!canExecuteTransaction()) return
        var outcome = EconomySystem.sellAnimalProduct(_uiState.value.farm, product, quantity)
        if (outcome.feedback is ActionFeedback.Success) {
            val earned = outcome.newTransaction?.coinDelta ?: 0
            val st = WorldExpansionSystem.syncProgress(
                WorldExpansionSystem.incrementMission(
                    outcome.snapshot.copy(stats = WorldExpansionSystem.grantXp(outcome.snapshot.stats.copy(totalEarnedCoins = outcome.snapshot.stats.totalEarnedCoins + earned), 18)),
                    MissionId.SELL_ITEM_1
                )
            )
            outcome = outcome.copy(snapshot = st)
        }
        applyOutcome(outcome, null)
    }

    // ---- Animals, Buildings, Vehicles ----
    fun buyAnimal(type: AnimalType) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.buyAnimal(_uiState.value.farm, type), null)
    }

    fun feedAnimal(id: String) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.feedAnimal(_uiState.value.farm, id), null)
    }

    fun upgradeAnimal(id: String) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.upgradeAnimal(_uiState.value.farm, id), null)
    }

    fun collectAnimalProduct(id: String) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.collectAnimalProduct(_uiState.value.farm, id), null)
    }

    fun startBuildingPlacement(type: BuildingType) {
        _uiState.update {
            it.copy(
                pendingBuildType = type,
                activeModal = ActiveModal.NONE,
                toast = ToastNotice(toastSeq++, "Ketuk petak lokasi hijau-emas di dunia 3D untuk menempatkan ${type.displayName}.")
            )
        }
    }

    fun cancelBuildingPlacement() {
        _uiState.update { it.copy(pendingBuildType = null) }
    }

    fun upgradeBuilding(buildingId: String) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.upgradeBuilding(_uiState.value.farm, buildingId), null)
    }

    fun collectBuildingProduct(buildingId: String) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.collectBuildingProduct(_uiState.value.farm, buildingId), null)
    }

    fun buyVehicle(type: VehicleType) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.buyVehicle(_uiState.value.farm, type), null)
    }

    fun upgradeVehicle(type: VehicleType) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.upgradeVehicle(_uiState.value.farm, type), null)
    }

    fun selectActiveVehicle(type: VehicleType?) {
        _uiState.update { it.copy(farm = it.farm.copy(activeVehicleType = type)) }
        persistCurrentFarm()
    }

    fun driveActiveVehicle(dx: Float, dz: Float) {
        _uiState.update { it.copy(farm = WorldExpansionSystem.driveActiveVehicle(it.farm, dx, dz)) }
    }

    fun executeActiveVehicleTask() {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.executeVehicleTask(_uiState.value.farm, _uiState.value.selectedSeedForPlanting), null)
    }

    // ---- Missions & Achievements ----
    fun claimMission(missionId: MissionId) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.claimMission(_uiState.value.farm, missionId), null)
    }

    fun claimAchievement(id: AchievementId) {
        if (!canExecuteTransaction()) return
        applyOutcome(WorldExpansionSystem.claimAchievement(_uiState.value.farm, id), null)
    }

    // ---- Save / Load / Backup / Restore / New Game ----
    fun manualSave() {
        val snap = _uiState.value.farm
        viewModelScope.launch {
            repository.saveSnapshot(snap)
            showToast("Permainan berhasil disimpan secara lokal (offline).")
        }
    }

    fun loadSavedGame() {
        viewModelScope.launch {
            val loaded = repository.loadGame()
            _uiState.update { it.copy(farm = loaded, hasExistingSave = true, inWorld = true, activeModal = ActiveModal.NONE) }
            showToast("Progres tersimpan berhasil dimuat.")
        }
    }

    fun createLocalBackup() {
        val snap = _uiState.value.farm
        viewModelScope.launch {
            when (val res = repository.backupLocally(snap)) {
                is BackupResult.Success -> showToast("Backup lokal dibuat (${res.sizeBytes / 1024 + 1} KB).")
                is BackupResult.Error -> showToast(res.reason, isError = true)
            }
        }
    }

    fun restoreFromBackup() {
        viewModelScope.launch {
            when (val res = repository.restoreLocalBackup()) {
                is RestoreResult.Restored -> {
                    _uiState.update { it.copy(farm = res.snapshot) }
                    showToast("Data berhasil dipulihkan dari backup lokal.")
                }
                is RestoreResult.Corrupted -> showToast("Backup rusak: ${res.reason}", isError = true)
                RestoreResult.Missing -> showToast("Belum ada file backup lokal.", isError = true)
            }
        }
    }

    fun confirmNewGame() {
        viewModelScope.launch {
            val fresh = repository.startNewGame()
            _uiState.update {
                it.copy(
                    farm = fresh,
                    hasExistingSave = true,
                    inWorld = true,
                    activeModal = ActiveModal.NONE,
                    pendingBuildType = null,
                    camera = IsometricCameraState()
                )
            }
            showToast("Permainan baru dimulai dengan 5.000 Coins.")
        }
    }

    fun persistCurrentFarm() {
        val snap = _uiState.value.farm
        viewModelScope.launch { repository.saveSnapshot(snap) }
    }

    private fun applyOutcome(outcome: FarmingActionOutcome, targetPlotId: String?) {
        val (msg, isError) = when (val fb = outcome.feedback) {
            is ActionFeedback.Success -> fb.message to false
            is ActionFeedback.Info -> fb.message to false
            is ActionFeedback.Error -> fb.message to true
        }
        playFeedbackTone(isError)
        val visualEvent = if (targetPlotId != null && outcome.effectType != null) {
            FarmingVisualEvent(eventSeq++, targetPlotId, outcome.effectType)
        } else null

        _uiState.update {
            it.copy(
                farm = outcome.snapshot,
                toast = ToastNotice(toastSeq++, msg, isError),
                latestVisualEvent = visualEvent ?: it.latestVisualEvent
            )
        }
        val snap = outcome.snapshot
        val tx = outcome.newTransaction
        viewModelScope.launch {
            if (tx != null) {
                repository.saveSnapshotWithTransaction(snap, tx)
            } else {
                repository.saveSnapshot(snap)
            }
        }
    }

    private fun showToast(message: String, isError: Boolean = false) {
        playFeedbackTone(isError)
        _uiState.update { it.copy(toast = ToastNotice(toastSeq++, message, isError)) }
    }

    // ---- DataStore Settings ----
    fun updateGraphicsQuality(quality: GraphicsQuality) { viewModelScope.launch { repository.updateQuality(quality) } }
    fun updateTargetFps(fps: Int) { viewModelScope.launch { repository.updateTargetFps(fps) } }
    fun updateShadowsEnabled(enabled: Boolean) { viewModelScope.launch { repository.updateShadowsEnabled(enabled) } }
    fun updateSoundEnabled(enabled: Boolean) { viewModelScope.launch { repository.updateSoundEnabled(enabled) } }
    fun updateMusicEnabled(enabled: Boolean) { viewModelScope.launch { repository.updateMusicEnabled(enabled) } }
    fun updatePanSensitivity(value: Float) { viewModelScope.launch { repository.updatePanSensitivity(value) } }
    fun updateShowGridDebug(enabled: Boolean) { viewModelScope.launch { repository.updateShowGridDebug(enabled) } }

    // ---- FarmWorldRendererListener ----
    override fun onObjectTapped(objectId: String?) {
        val pendingBuild = _uiState.value.pendingBuildType
        if (pendingBuild != null) {
            if (objectId != null && objectId.startsWith("slot:")) {
                val slotId = objectId.removePrefix("slot:")
                val outcome = WorldExpansionSystem.buyAndPlaceBuilding(_uiState.value.farm, pendingBuild, slotId)
                _uiState.update { it.copy(pendingBuildType = null) }
                applyOutcome(outcome, null)
            } else {
                showToast("Ketuk salah satu kotak hijau-emas untuk menempatkan bangunan.", isError = true)
            }
            return
        }

        _uiState.update { state ->
            if (objectId == "storage_shed") {
                state.copy(selectedObjectId = objectId, activeModal = ActiveModal.ECONOMY_HUB)
            } else {
                state.copy(selectedObjectId = objectId)
            }
        }
    }

    override fun onCameraChanged(camera: IsometricCameraState) = _uiState.update { it.copy(camera = camera) }
    override fun onAssetSourcesResolved(sources: Map<String, AssetSource>) = _uiState.update { it.copy(assetSources = sources) }
    override fun onRendererError(message: String) = _uiState.update { it.copy(rendererError = message) }
    override fun onRendererReady() = _uiState.update { it.copy(isReady = true) }

    override fun onCleared() {
        persistCurrentFarm()
        try { toneGen?.release() } catch (_: Throwable) {}
        super.onCleared()
    }

    class Factory(private val repository: FarmRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FarmGameViewModel(repository) as T
    }
}
