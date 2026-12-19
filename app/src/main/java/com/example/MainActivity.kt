package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.app.FarmingWorldApp
import com.example.rendering.filament.FilamentSurfaceHost
import com.example.ui.hud.CameraControlStrip
import com.example.ui.hud.SelectedObjectPanel
import com.example.ui.hud.TopHudBar
import com.example.ui.hud.TutorialBanner
import com.example.ui.hud.VehicleControlPad
import com.example.ui.menu.MainMenuOverlay
import com.example.ui.sheets.ConfirmNewGameDialog
import com.example.ui.sheets.EconomyHubSheet
import com.example.ui.sheets.FarmOperationsSheet
import com.example.ui.sheets.PauseMenuDialog
import com.example.ui.sheets.SeedSelectorSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FarmingWorldTheme
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.ParchmentCard
import com.example.ui.viewmodel.ActiveModal
import com.example.ui.viewmodel.FarmGameViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: FarmGameViewModel by viewModels {
        val app = application as FarmingWorldApp
        FarmGameViewModel.Factory(app.farmRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBarsForLandscapeGame()
        setContent {
            FarmingWorldTheme {
                FarmingWorldRootScreen(
                    viewModel = viewModel,
                    onExitApp = {
                        viewModel.persistCurrentFarm()
                        finishAffinity()
                    }
                )
            }
        }
    }

    override fun onPause() {
        viewModel.persistCurrentFarm()
        super.onPause()
    }

    private fun hideSystemBarsForLandscapeGame() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }
}

@Composable
private fun FarmingWorldRootScreen(
    viewModel: FarmGameViewModel,
    onExitApp: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.activeModal != ActiveModal.NONE || state.pendingBuildType != null || state.inWorld) {
        when {
            state.activeModal != ActiveModal.NONE -> viewModel.closeModal()
            state.pendingBuildType != null -> viewModel.cancelBuildingPlacement()
            state.inWorld -> viewModel.openModal(ActiveModal.PAUSE)
        }
    }

    LaunchedEffect(state.toast?.id) {
        if (state.toast != null) {
            delay(2800L)
            viewModel.dismissToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real 3D Filament World Viewport (always alive behind menu & HUD)
        FilamentSurfaceHost(
            renderState = state.renderSceneState,
            listener = viewModel,
            interactionsEnabled = state.inWorld && state.activeModal == ActiveModal.NONE,
            modifier = Modifier.fillMaxSize()
        )

        // Renderer error fallback banner (only if native Filament fails on device)
        state.rendererError?.let { err ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ParchmentCard,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Box(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "${stringResource(R.string.hud_no_render_fallback_title)}: $err",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed
                    )
                }
            }
        }

        // Main Menu Overlay
        AnimatedVisibility(
            visible = !state.inWorld,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MainMenuOverlay(
                hasExistingSave = state.hasExistingSave,
                onContinueGame = viewModel::enterWorld,
                onNewGame = {
                    if (state.hasExistingSave) {
                        viewModel.openModal(ActiveModal.CONFIRM_NEW_GAME)
                    } else {
                        viewModel.confirmNewGame()
                    }
                },
                onOpenSettings = { viewModel.openModal(ActiveModal.SETTINGS) },
                onExitApp = onExitApp
            )
        }

        // Active Gameplay HUD
        AnimatedVisibility(
            visible = state.inWorld,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                TopHudBar(
                    farm = state.farm,
                    gameSpeed = state.gameSpeed,
                    onSelectSpeed = viewModel::setGameSpeed,
                    onOpenEconomyHub = { viewModel.openModal(ActiveModal.ECONOMY_HUB) },
                    onOpenOperations = { viewModel.openModal(ActiveModal.FARM_OPERATIONS) },
                    onOpenPause = { viewModel.openModal(ActiveModal.PAUSE) },
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                // Tutorial banner for first-time players
                if (!state.farm.stats.tutorialCompleted && state.pendingBuildType == null && state.activeModal == ActiveModal.NONE) {
                    TutorialBanner(
                        step = state.farm.stats.tutorialStep,
                        onNext = viewModel::advanceTutorial,
                        onSkip = viewModel::dismissTutorial,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 68.dp)
                    )
                }

                // Building placement mode banner
                state.pendingBuildType?.let { pending ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ParchmentCard.copy(alpha = 0.96f),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .testTag("build_placement_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Ketuk lokasi hijau-emas untuk ${pending.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkDark
                            )
                            Button(
                                onClick = viewModel::cancelBuildingPlacement,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = InkDark),
                                modifier = Modifier.height(48.dp).testTag("cancel_build_placement_button")
                            ) {
                                Text("Batal", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Subtle gesture hint pill when nothing is selected
                if (state.selectedObject == null && state.pendingBuildType == null && state.farm.activeVehicleType == null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ParchmentCard.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hud_gesture_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkDark,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                // Touchscreen Vehicle Control D-pad (bottom-left)
                state.farm.activeVehicleType?.let { activeVehicle ->
                    if (state.pendingBuildType == null) {
                        VehicleControlPad(
                            vehicleType = activeVehicle,
                            onDrive = viewModel::driveActiveVehicle,
                            onExecuteTask = viewModel::executeActiveVehicleTask,
                            onClose = { viewModel.selectActiveVehicle(null) },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 12.dp, bottom = 12.dp)
                        )
                    }
                }

                // Right-side Camera Zoom/Reset strip
                CameraControlStrip(
                    zoom = state.camera.zoom,
                    onZoomIn = viewModel::zoomIn,
                    onZoomOut = viewModel::zoomOut,
                    onResetCamera = viewModel::resetCamera,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                )

                // Context-sensitive Selected Object / Farming Actions Card
                val selectedObj = state.selectedObject
                AnimatedVisibility(
                    visible = selectedObj != null && state.pendingBuildType == null,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = 10.dp,
                            start = if (state.farm.activeVehicleType != null) 186.dp else 16.dp,
                            end = 76.dp
                        )
                ) {
                    if (selectedObj != null) {
                        SelectedObjectPanel(
                            worldObject = selectedObj,
                            plotState = state.selectedPlot,
                            assetSource = state.assetSources[selectedObj.id],
                            showGridDebug = state.settings.showGridDebug,
                            fertilizerCount = state.farm.fertilizerCount,
                            onPlow = viewModel::plowSelectedPlot,
                            onOpenSeedPicker = { viewModel.openModal(ActiveModal.SEED_SELECTOR) },
                            onWater = viewModel::waterSelectedPlot,
                            onFertilize = { viewModel.fertilizeSelectedPlot() },
                            onHarvest = viewModel::harvestSelectedPlot,
                            onOpenInventory = { viewModel.openModal(ActiveModal.ECONOMY_HUB) },
                            onDismiss = viewModel::clearSelection
                        )
                    }
                }

                // Transient feedback toast below top bar
                AnimatedVisibility(
                    visible = state.toast != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 66.dp)
                ) {
                    state.toast?.let { notice ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (notice.isError) DangerRed else MeadowGreenDark,
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = notice.message,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Modals
        when (state.activeModal) {
            ActiveModal.SEED_SELECTOR -> {
                SeedSelectorSheet(
                    coins = state.farm.coins,
                    plotLabel = state.selectedPlot?.label ?: "Petak Lahan",
                    seedStock = state.farm.seedStock,
                    selectedCrop = state.selectedSeedForPlanting,
                    onSelectCrop = viewModel::selectCropSeed,
                    onBuySeed = { crop -> viewModel.buySeed(crop, 1) },
                    onPlantCrop = { crop -> viewModel.plantSelectedCrop(crop) },
                    onDismiss = viewModel::closeModal
                )
            }
            ActiveModal.ECONOMY_HUB -> {
                EconomyHubSheet(
                    farm = state.farm,
                    onBuySeed = viewModel::buySeed,
                    onBuyFertilizer = viewModel::buyFertilizer,
                    onBuyTool = viewModel::buyTool,
                    onSellHarvest = viewModel::sellHarvest,
                    onSellAnimalProduct = viewModel::sellAnimalProduct,
                    onStartBuildPlacement = viewModel::startBuildingPlacement,
                    onUpgradeBuilding = viewModel::upgradeBuilding,
                    onCollectBuildingProduct = viewModel::collectBuildingProduct,
                    onBuyAnimal = viewModel::buyAnimal,
                    onFeedAnimal = viewModel::feedAnimal,
                    onUpgradeAnimal = viewModel::upgradeAnimal,
                    onCollectAnimalProduct = viewModel::collectAnimalProduct,
                    onBuyVehicle = viewModel::buyVehicle,
                    onUpgradeVehicle = viewModel::upgradeVehicle,
                    onDriveVehicle = { type -> viewModel.selectActiveVehicle(type) },
                    onDismiss = viewModel::closeModal
                )
            }
            ActiveModal.FARM_OPERATIONS -> {
                FarmOperationsSheet(
                    farm = state.farm,
                    onClaimMission = viewModel::claimMission,
                    onClaimAchievement = viewModel::claimAchievement,
                    onManualSave = viewModel::manualSave,
                    onLoadGame = viewModel::loadSavedGame,
                    onCreateBackup = viewModel::createLocalBackup,
                    onRestoreBackup = viewModel::restoreFromBackup,
                    onRequestNewGame = { viewModel.openModal(ActiveModal.CONFIRM_NEW_GAME) },
                    onDismiss = viewModel::closeModal
                )
            }
            ActiveModal.SETTINGS -> {
                SettingsSheet(
                    settings = state.settings,
                    onQualityChange = viewModel::updateGraphicsQuality,
                    onFpsChange = viewModel::updateTargetFps,
                    onShadowsChange = viewModel::updateShadowsEnabled,
                    onSoundChange = viewModel::updateSoundEnabled,
                    onMusicChange = viewModel::updateMusicEnabled,
                    onPanSensitivityChange = viewModel::updatePanSensitivity,
                    onGridDebugChange = viewModel::updateShowGridDebug,
                    onDismiss = viewModel::closeModal
                )
            }
            ActiveModal.PAUSE -> {
                PauseMenuDialog(
                    onResume = viewModel::closeModal,
                    onManualSave = viewModel::manualSave,
                    onOpenSettings = { viewModel.openModal(ActiveModal.SETTINGS) },
                    onBackToMenu = viewModel::backToMenu,
                    onExitApp = onExitApp
                )
            }
            ActiveModal.CONFIRM_NEW_GAME -> {
                ConfirmNewGameDialog(
                    onConfirm = viewModel::confirmNewGame,
                    onCancel = viewModel::closeModal
                )
            }
            ActiveModal.NONE -> Unit
        }
    }
}
