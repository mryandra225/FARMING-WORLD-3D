package com.example.rendering.filament

import android.content.Context
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import com.example.core.math.Vec3
import com.example.data.local.datastore.GameSettings
import com.example.data.local.datastore.GraphicsQuality
import com.example.engine.camera.IsometricCameraState
import com.example.engine.world.WorldObjectCategory
import com.example.engine.world.WorldObjectSpec
import com.example.engine.world.WorldSceneRegistry
import com.example.gameplay.model.AnimalState
import com.example.gameplay.model.BuildingType
import com.example.gameplay.model.CropType
import com.example.gameplay.model.FarmingEffectType
import com.example.gameplay.model.FarmingVisualEvent
import com.example.gameplay.model.PlacedBuilding
import com.example.gameplay.model.PlotState
import com.example.gameplay.model.PlotStatus
import com.example.gameplay.model.VehicleState
import com.example.gameplay.model.VehicleType
import com.example.gameplay.model.WorldExpansionRegistry
import com.example.rendering.api.AssetSource
import com.example.rendering.api.FarmWorldRendererListener
import com.example.rendering.api.RenderSceneState
import com.example.rendering.assets.GlbAssetCache
import com.example.rendering.assets.LoadedModelHandle
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.Utils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private class PlotVisualBundle(
    val spec: WorldObjectSpec,
    val soilEmpty: LoadedModelHandle?,
    val soilPlowed: LoadedModelHandle?,
    val soilWet: LoadedModelHandle?,
    var activeSoil: LoadedModelHandle? = null,
    var activeCropKey: String? = null,
    var activeCropHandle: LoadedModelHandle? = null,
    val cachedCrops: MutableMap<String, LoadedModelHandle> = mutableMapOf(),
    var bounceTimer: Float = 0f,
    var lastEffectType: FarmingEffectType? = null
)

private class ActiveBurst(
    val handle: LoadedModelHandle,
    val origin: Vec3,
    var elapsed: Float = 0f,
    val duration: Float = 0.72f
)

/**
 * Real 3D Google Filament rendering engine for FARMING WORLD 3D.
 * Manages Engine, Scene, View, Orthographic Isometric Camera, GLB caching,
 * dynamic soil & 9-crop 3D visuals, shadows, lighting, picking ring, and animations.
 */
class FilamentFarmController(
    private val context: Context,
    private val surfaceView: SurfaceView,
    private val listener: FarmWorldRendererListener
) : Choreographer.FrameCallback {

    companion object {
        init {
            Utils.init()
        }
    }

    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var scene: Scene? = null
    private var filamentView: View? = null
    private var camera: Camera? = null
    private var swapChain: SwapChain? = null
    private var skybox: Skybox? = null
    private var indirectLight: IndirectLight? = null
    private var sunEntity: Int = 0
    private var assetCache: GlbAssetCache? = null

    private var uiHelper: UiHelper? = null
    private var displayHelper: DisplayHelper? = null
    private val choreographer = Choreographer.getInstance()

    private val staticHandles = mutableMapOf<String, LoadedModelHandle>()
    private val plotBundles = mutableMapOf<String, PlotVisualBundle>()
    private val dynamicBuildingHandles = mutableMapOf<String, LoadedModelHandle>()
    private val dynamicAnimalHandles = mutableMapOf<String, LoadedModelHandle>()
    private val dynamicVehicleHandles = mutableMapOf<VehicleType, LoadedModelHandle>()
    private val buildSlotHandles = mutableMapOf<String, LoadedModelHandle>()
    private var selectionRing: LoadedModelHandle? = null
    private var waterParticlePool: LoadedModelHandle? = null
    private var sparkleParticlePool: LoadedModelHandle? = null
    private var activeBurst: ActiveBurst? = null

    private var currentState = RenderSceneState()
    private var lastAppliedQuality: GraphicsQuality? = null
    private var lastAppliedShadows: Boolean? = null
    private var lastVisualEventId: Long = -1L

    private var viewportW: Int = 1280
    private var viewportH: Int = 720
    private var animTimeSec: Float = 0f
    private var lastFrameNanos: Long = 0L
    private var lastRenderedNanos: Long = 0L
    private var isResumed: Boolean = false
    private var isDestroyed: Boolean = false

    private val matrixBuf = FloatArray(16)
    private var lastSkyBucket: Int = -1

    fun start() {
        if (engine != null || isDestroyed) return
        try {
            val eng = Engine.create()
            engine = eng
            val rnd = eng.createRenderer()
            renderer = rnd
            val scn = eng.createScene()
            scene = scn
            val v = eng.createView()
            filamentView = v

            val camEntity = EntityManager.get().create()
            val cam = eng.createCamera(camEntity)
            camera = cam
            v.scene = scn
            v.camera = cam
            v.isPostProcessingEnabled = false // Fast & crisp on mid-range GPUs

            setupLighting(eng, scn)
            val cache = GlbAssetCache(context, eng)
            assetCache = cache
            buildWorldGeometry(eng, scn, cache)

            displayHelper = DisplayHelper(context)
            uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                renderCallback = object : UiHelper.RendererCallback {
                    override fun onNativeWindowChanged(surface: Surface) {
                        swapChain?.let {
                            eng.destroySwapChain(it)
                            swapChain = null
                        }
                        swapChain = eng.createSwapChain(surface)
                        surfaceView.display?.let { d ->
                            displayHelper?.attach(rnd, d)
                        }
                    }

                    override fun onDetachedFromSurface() {
                        displayHelper?.detach()
                        swapChain?.let {
                            eng.destroySwapChain(it)
                            swapChain = null
                        }
                    }

                    override fun onResized(width: Int, height: Int) {
                        viewportW = width.coerceAtLeast(1)
                        viewportH = height.coerceAtLeast(1)
                        v.viewport = Viewport(0, 0, viewportW, viewportH)
                        applyCamera(currentState.camera)
                    }
                }
                attachTo(surfaceView)
            }

            applySettings(currentState.settings)
            applyCamera(currentState.camera)
            listener.onRendererReady()
            if (isResumed) {
                choreographer.postFrameCallback(this)
            }
        } catch (t: Throwable) {
            listener.onRendererError(t.message ?: "Gagal memuat engine Filament 3D")
        }
    }

    private fun setupLighting(eng: Engine, scn: Scene) {
        val sb = Skybox.Builder().color(0.49f, 0.72f, 0.87f, 1.0f).build(eng)
        skybox = sb
        scn.skybox = sb

        // Warm sky-above / soft grass-bounce spherical harmonics ambient light
        val sh = FloatArray(27)
        // Band 0 (overall ambient sky light)
        sh[0] = 0.56f; sh[1] = 0.62f; sh[2] = 0.66f
        // Band 1 Y (sky bright blue-white above, warm earth bounce below)
        sh[3] = 0.20f; sh[4] = 0.22f; sh[5] = 0.16f
        // Band 1 Z & X subtle directional warmth
        sh[9] = 0.10f; sh[10] = 0.08f; sh[11] = 0.05f
        val ibl = IndirectLight.Builder()
            .irradiance(3, sh)
            .intensity(32_000f)
            .build(eng)
        indirectLight = ibl
        scn.indirectLight = ibl

        sunEntity = EntityManager.get().create()
        val shadowOptions = LightManager.ShadowOptions().apply {
            mapSize = 1024
            constantBias = 0.004f
            normalBias = 0.45f
            shadowFar = 34f
        }
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.95f, 0.85f)
            .intensity(112_000f)
            .direction(-0.56f, -0.78f, -0.36f)
            .castShadows(true)
            .shadowOptions(shadowOptions)
            .build(eng, sunEntity)
        scn.addEntity(sunEntity)
    }

    private fun buildWorldGeometry(eng: Engine, scn: Scene, cache: GlbAssetCache) {
        val resolvedSources = mutableMapOf<String, AssetSource>()

        // Diorama 3D ground island (grass top + layered soil cliff)
        cache.spawnModel(
            modelName = "terrain_base",
            fallbackSize = Triple(14.8f, 1.0f, 12.2f),
            fallbackColorRgba = floatArrayOf(0.28f, 0.55f, 0.16f, 1f)
        )?.let { terrain ->
            scn.addEntities(terrain.entities)
            setShadows(eng, terrain.entities, cast = false, receive = true)
            setTransform(eng, terrain.rootEntity, 0.1f, 0f, 0.0f, 0f, 14.8f, 1.2f, 12.2f)
            staticHandles["terrain"] = terrain
            resolvedSources["terrain"] = terrain.source
        }

        // Static world objects & 6 dynamic plots
        for (spec in WorldSceneRegistry.worldObjects) {
            if (spec.plotId != null) {
                val empty = cache.spawnModel("farm_plot_empty", Triple(1.66f, 0.16f, 1.66f), spec.fallbackColorRgba)
                val plowed = cache.spawnModel("farm_plot_plowed", Triple(1.66f, 0.16f, 1.66f), floatArrayOf(0.36f, 0.22f, 0.10f, 1f))
                val wet = cache.spawnModel("farm_plot_wet", Triple(1.66f, 0.16f, 1.66f), floatArrayOf(0.18f, 0.10f, 0.05f, 1f))
                empty?.let {
                    setShadows(eng, it.entities, cast = false, receive = true)
                    setTransform(eng, it.rootEntity, spec.worldPos.x, spec.worldPos.y, spec.worldPos.z, 0f, 1f, 1f, 1f)
                }
                plowed?.let {
                    setShadows(eng, it.entities, cast = false, receive = true)
                    setTransform(eng, it.rootEntity, spec.worldPos.x, spec.worldPos.y, spec.worldPos.z, 0f, 1f, 1f, 1f)
                }
                wet?.let {
                    setShadows(eng, it.entities, cast = false, receive = true)
                    setTransform(eng, it.rootEntity, spec.worldPos.x, spec.worldPos.y, spec.worldPos.z, 0f, 1f, 1f, 1f)
                }
                plotBundles[spec.plotId] = PlotVisualBundle(spec, empty, plowed, wet)
                resolvedSources[spec.id] = empty?.source ?: AssetSource.PLACEHOLDER
            } else {
                val boxSize = Triple(
                    (spec.hitBox.maxX - spec.hitBox.minX).coerceAtLeast(0.4f),
                    (spec.hitBox.maxY - spec.hitBox.minY).coerceAtLeast(0.15f),
                    (spec.hitBox.maxZ - spec.hitBox.minZ).coerceAtLeast(0.4f)
                )
                val handle = cache.spawnModel(spec.modelName, boxSize, spec.fallbackColorRgba)
                if (handle != null) {
                    scn.addEntities(handle.entities)
                    val casts = spec.category != WorldObjectCategory.ROAD && spec.category != WorldObjectCategory.WATER
                    setShadows(eng, handle.entities, cast = casts, receive = true)
                    setTransform(
                        eng,
                        handle.rootEntity,
                        spec.worldPos.x,
                        spec.worldPos.y,
                        spec.worldPos.z,
                        spec.rotationDegY,
                        spec.scale.x,
                        spec.scale.y,
                        spec.scale.z
                    )
                    staticHandles[spec.id] = handle
                    resolvedSources[spec.id] = handle.source
                }
            }
        }

        // Golden selection indicator ring
        selectionRing = cache.spawnModel(
            modelName = "selection_ring",
            fallbackSize = Triple(1.7f, 0.06f, 1.7f),
            fallbackColorRgba = floatArrayOf(1.0f, 0.78f, 0.16f, 1f)
        )?.also {
            setShadows(eng, it.entities, cast = false, receive = false)
        }

        // Activity particle pools
        waterParticlePool = cache.spawnModel(
            modelName = "particle_water",
            fallbackSize = Triple(0.5f, 0.5f, 0.5f),
            fallbackColorRgba = floatArrayOf(0.28f, 0.76f, 0.98f, 1f)
        )?.also {
            setShadows(eng, it.entities, cast = false, receive = false)
        }
        sparkleParticlePool = cache.spawnModel(
            modelName = "particle_sparkle",
            fallbackSize = Triple(0.5f, 0.5f, 0.5f),
            fallbackColorRgba = floatArrayOf(1.0f, 0.84f, 0.18f, 1f)
        )?.also {
            setShadows(eng, it.entities, cast = false, receive = false)
        }

        listener.onAssetSourcesResolved(resolvedSources)
        // Build slot indicator pads (shown only while player selects a building location)
        for (slot in WorldExpansionRegistry.buildSlots) {
            cache.spawnModel(
                modelName = "build_slot_pad",
                fallbackSize = Triple(2.2f, 0.08f, 1.8f),
                fallbackColorRgba = floatArrayOf(0.42f, 0.80f, 0.34f, 0.9f)
            )?.let { pad ->
                setShadows(eng, pad.entities, cast = false, receive = false)
                setTransform(eng, pad.rootEntity, slot.worldX, 0.02f, slot.worldZ, 0f, 1f, 1f, 1f)
                buildSlotHandles[slot.slotId] = pad
            }
        }
        syncPlots(currentState.plots)
        syncBuildings(currentState.buildings, currentState.pendingBuildType)
        syncAnimals(currentState.animals)
        syncVehicles(currentState.vehicles)
    }

    fun updateState(newState: RenderSceneState) {
        currentState = newState
        if (engine == null) return
        applyCamera(newState.camera)
        applySettings(newState.settings)
        syncPlots(newState.plots)
        syncBuildings(newState.buildings, newState.pendingBuildType)
        syncAnimals(newState.animals)
        syncVehicles(newState.vehicles)
        updateSelectionRing(newState.selectedObjectId)
        updateDaylightMood(newState.gameMinutesOfDay)

        val ev = newState.latestVisualEvent
        if (ev != null && ev.id != lastVisualEventId) {
            lastVisualEventId = ev.id
            triggerPlotActivity(ev)
        }
    }

    private fun applyCamera(camState: IsometricCameraState) {
        val cam = camera ?: return
        val aspect = viewportW.toFloat() / viewportH.coerceAtLeast(1).toFloat()
        val halfH = camState.orthoHalfHeight.toDouble()
        val halfW = camState.orthoHalfWidth(aspect).toDouble()
        cam.setProjection(Camera.Projection.ORTHO, -halfW, halfW, -halfH, halfH, 0.5, 100.0)
        val eye = camState.eyePosition()
        val tgt = camState.targetPosition()
        cam.lookAt(
            eye.x.toDouble(), eye.y.toDouble(), eye.z.toDouble(),
            tgt.x.toDouble(), tgt.y.toDouble(), tgt.z.toDouble(),
            0.0, 1.0, 0.0
        )
    }

    private fun applySettings(settings: GameSettings) {
        val eng = engine ?: return
        val v = filamentView ?: return
        if (settings.quality == lastAppliedQuality && settings.shadowsEnabled == lastAppliedShadows) return
        lastAppliedQuality = settings.quality
        lastAppliedShadows = settings.shadowsEnabled

        v.antiAliasing = when (settings.quality) {
            GraphicsQuality.LOW -> View.AntiAliasing.NONE
            GraphicsQuality.BALANCED -> View.AntiAliasing.FXAA
            GraphicsQuality.HIGH -> View.AntiAliasing.FXAA
        }
        v.isShadowingEnabled = settings.shadowsEnabled && settings.quality != GraphicsQuality.LOW
        val li = eng.lightManager.getInstance(sunEntity)
        if (li != 0) {
            eng.lightManager.setShadowCaster(li, settings.shadowsEnabled && settings.quality != GraphicsQuality.LOW)
        }
    }

    private fun updateDaylightMood(minutesOfDay: Float) {
        val bucket = (minutesOfDay / 20f).toInt()
        if (bucket == lastSkyBucket) return
        lastSkyBucket = bucket
        val eng = engine ?: return
        val scn = scene ?: return

        // Soft daylight arc: morning bright -> noon crisp sky -> late afternoon warm amber -> gentle blue twilight
        val t = (minutesOfDay % 1440f) / 1440f
        val sunHeight = sin((t - 0.25f) * 2.0 * PI).toFloat()
        val dayFactor = ((sunHeight + 0.25f) / 1.25f).coerceIn(0.18f, 1.0f)

        val skyR = 0.26f + 0.30f * dayFactor
        val skyG = 0.36f + 0.40f * dayFactor
        val skyB = 0.50f + 0.38f * dayFactor

        skybox?.let { eng.destroySkybox(it) }
        val newSb = Skybox.Builder().color(skyR, skyG, skyB, 1.0f).build(eng)
        skybox = newSb
        scn.skybox = newSb

        val li = eng.lightManager.getInstance(sunEntity)
        if (li != 0) {
            val warmth = 1.0f - (dayFactor - 0.18f) * 0.4f
            eng.lightManager.setColor(li, 1.0f, (0.94f - warmth * 0.08f).coerceIn(0.75f, 1f), (0.88f - warmth * 0.18f).coerceIn(0.62f, 1f))
            eng.lightManager.setIntensity(li, 78_000f + 46_000f * dayFactor)
        }
    }

    private fun syncPlots(plots: List<PlotState>) {
        val eng = engine ?: return
        val scn = scene ?: return
        val cache = assetCache ?: return

        for (plot in plots) {
            val bundle = plotBundles[plot.plotId] ?: continue
            val desiredSoil = when {
                plot.status == PlotStatus.EMPTY -> bundle.soilEmpty
                plot.moisture >= 0.40f -> bundle.soilWet
                else -> bundle.soilPlowed
            }
            if (bundle.activeSoil !== desiredSoil) {
                bundle.activeSoil?.let { scn.removeEntities(it.entities) }
                desiredSoil?.let { scn.addEntities(it.entities) }
                bundle.activeSoil = desiredSoil
            }

            val cropKey = resolveCropModelName(plot)
            if (bundle.activeCropKey != cropKey) {
                bundle.activeCropHandle?.let { scn.removeEntities(it.entities) }
                bundle.activeCropKey = cropKey
                if (cropKey == null) {
                    bundle.activeCropHandle = null
                } else {
                    val spawned = bundle.cachedCrops[cropKey] ?: run {
                        val color = cropColorRgba(plot.cropType)
                        cache.spawnModel(cropKey, Triple(0.95f, 0.55f, 0.95f), color)?.also {
                            bundle.cachedCrops[cropKey] = it
                        }
                    }
                    if (spawned != null) {
                        setShadows(eng, spawned.entities, cast = true, receive = true)
                        scn.addEntities(spawned.entities)
                    }
                    bundle.activeCropHandle = spawned
                }
            }
        }
    }

    private fun syncBuildings(buildings: List<PlacedBuilding>, pendingBuildType: BuildingType?) {
        val eng = engine ?: return
        val scn = scene ?: return
        val cache = assetCache ?: return

        for (b in buildings) {
            if (b.type.starterOwned) continue // Farmhouse & Warehouse already placed as core world objects
            if (!dynamicBuildingHandles.containsKey(b.id)) {
                val handle = cache.spawnModel(
                    modelName = b.type.modelName,
                    fallbackSize = Triple(2.0f, 1.8f, 1.8f),
                    fallbackColorRgba = floatArrayOf(0.75f, 0.45f, 0.25f, 1f)
                )
                if (handle != null) {
                    setShadows(eng, handle.entities, cast = true, receive = true)
                    scn.addEntities(handle.entities)
                    setTransform(eng, handle.rootEntity, b.worldX, 0f, b.worldZ, 0f, 1f, 1f, 1f)
                    dynamicBuildingHandles[b.id] = handle
                }
            }
        }

        // Toggle build-slot pads when player enters placement mode
        val occupiedSlots = buildings.map { it.slotId }.toSet()
        for ((slotId, pad) in buildSlotHandles) {
            val show = pendingBuildType != null && !occupiedSlots.contains(slotId)
            if (show) scn.addEntities(pad.entities) else scn.removeEntities(pad.entities)
        }
    }

    private fun syncAnimals(animals: List<AnimalState>) {
        val eng = engine ?: return
        val scn = scene ?: return
        val cache = assetCache ?: return
        val aliveIds = animals.map { it.id }.toSet()

        val iter = dynamicAnimalHandles.iterator()
        while (iter.hasNext()) {
            val (id, handle) = iter.next()
            if (!aliveIds.contains(id)) {
                scn.removeEntities(handle.entities)
                iter.remove()
            }
        }

        for (a in animals) {
            if (!dynamicAnimalHandles.containsKey(a.id)) {
                val handle = cache.spawnModel(
                    modelName = a.type.modelName,
                    fallbackSize = Triple(0.55f, 0.55f, 0.75f),
                    fallbackColorRgba = floatArrayOf(0.92f, 0.90f, 0.84f, 1f)
                )
                if (handle != null) {
                    setShadows(eng, handle.entities, cast = true, receive = true)
                    scn.addEntities(handle.entities)
                    setTransform(eng, handle.rootEntity, a.homeX, 0f, a.homeZ, 0f, 1f, 1f, 1f)
                    dynamicAnimalHandles[a.id] = handle
                }
            }
        }
    }

    private fun syncVehicles(vehicles: List<VehicleState>) {
        val eng = engine ?: return
        val scn = scene ?: return
        val cache = assetCache ?: return
        val ownedTypes = vehicles.map { it.type }.toSet()

        val iter = dynamicVehicleHandles.iterator()
        while (iter.hasNext()) {
            val (t, handle) = iter.next()
            if (!ownedTypes.contains(t)) {
                scn.removeEntities(handle.entities)
                iter.remove()
            }
        }

        for (v in vehicles) {
            if (!dynamicVehicleHandles.containsKey(v.type)) {
                val handle = cache.spawnModel(
                    modelName = v.type.modelName,
                    fallbackSize = Triple(0.9f, 0.8f, 1.3f),
                    fallbackColorRgba = floatArrayOf(0.85f, 0.65f, 0.16f, 1f)
                )
                if (handle != null) {
                    setShadows(eng, handle.entities, cast = true, receive = true)
                    scn.addEntities(handle.entities)
                    dynamicVehicleHandles[v.type] = handle
                }
            }
        }
    }

    private fun resolveCropModelName(plot: PlotState): String? {
        val crop = plot.cropType ?: return null
        return when (plot.visualStage) {
            1 -> "crop_stage_planted"
            2 -> "crop_stage_growing"
            3 -> crop.readyModelName
            else -> null
        }
    }

    private fun cropColorRgba(crop: CropType?): FloatArray {
        val hex = crop?.accentHex ?: 0xFF4CAF50
        return floatArrayOf(
            ((hex shr 16) and 0xFF) / 255f,
            ((hex shr 8) and 0xFF) / 255f,
            (hex and 0xFF) / 255f,
            1f
        )
    }

    private fun triggerPlotActivity(event: FarmingVisualEvent) {
        val eng = engine ?: return
        val scn = scene ?: return
        val bundle = plotBundles[event.plotId] ?: return
        bundle.bounceTimer = 0.42f
        bundle.lastEffectType = event.type

        // Clean previous burst
        activeBurst?.let { scn.removeEntities(it.handle.entities) }
        val particleHandle = when (event.type) {
            FarmingEffectType.WATER -> waterParticlePool
            FarmingEffectType.FERTILIZE, FarmingEffectType.HARVEST, FarmingEffectType.PLANT -> sparkleParticlePool
            FarmingEffectType.PLOW -> null
        }
        if (particleHandle != null) {
            scn.addEntities(particleHandle.entities)
            activeBurst = ActiveBurst(
                handle = particleHandle,
                origin = bundle.spec.worldPos
            )
        }
    }

    private fun updateSelectionRing(selectedId: String?) {
        val scn = scene ?: return
        val ring = selectionRing ?: return
        val spec = WorldSceneRegistry.findById(selectedId)
        if (spec == null) {
            scn.removeEntities(ring.entities)
        } else {
            scn.addEntities(ring.entities)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (isDestroyed || !isResumed) return
        choreographer.postFrameCallback(this)

        val targetFps = currentState.settings.targetFps
        val minIntervalNanos = if (targetFps == 30) 31_000_000L else 0L
        if (minIntervalNanos > 0L && (frameTimeNanos - lastRenderedNanos) < minIntervalNanos) {
            return
        }
        lastRenderedNanos = frameTimeNanos

        val dt = if (lastFrameNanos == 0L) 0.016f
        else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNanos = frameTimeNanos
        animTimeSec += dt

        animateWorld(dt)

        val eng = engine ?: return
        val rnd = renderer ?: return
        val v = filamentView ?: return
        val sc = swapChain ?: return
        if (uiHelper?.isReadyToRender == true) {
            if (rnd.beginFrame(sc, frameTimeNanos)) {
                rnd.render(v)
                rnd.endFrame()
            }
        }
    }

    private fun animateWorld(dt: Float) {
        val eng = engine ?: return
        val scn = scene ?: return

        // Gentle tree breeze sway & river shimmer
        for (spec in WorldSceneRegistry.worldObjects) {
            if (spec.plotId != null) continue
            val handle = staticHandles[spec.id] ?: continue
            if (spec.category == WorldObjectCategory.NATURE && spec.modelName.startsWith("tree_")) {
                val sway = sin(animTimeSec * 1.4f + spec.swayPhase) * 1.8f
                setTransform(
                    eng, handle.rootEntity,
                    spec.worldPos.x, spec.worldPos.y, spec.worldPos.z,
                    spec.rotationDegY + sway * 0.4f,
                    spec.scale.x, spec.scale.y, spec.scale.z
                )
            } else if (spec.isWater) {
                val bob = sin(animTimeSec * 2.2f + spec.swayPhase) * 0.018f
                setTransform(
                    eng, handle.rootEntity,
                    spec.worldPos.x, spec.worldPos.y + bob, spec.worldPos.z,
                    0f, 1f, 1f, 1f
                )
            }
        }

        // Dynamic plot bounce & crop growth sway/scale
        val plotById = currentState.plots.associateBy { it.plotId }
        for ((plotId, bundle) in plotBundles) {
            var bounceScaleY = 1f
            var bounceScaleXZ = 1f
            if (bundle.bounceTimer > 0f) {
                bundle.bounceTimer = max(0f, bundle.bounceTimer - dt)
                val p = bundle.bounceTimer / 0.42f
                val pulse = sin(p * PI.toFloat() * 2f) * 0.14f * p
                bounceScaleY = 1f + pulse
                bounceScaleXZ = 1f - pulse * 0.45f
            }

            bundle.activeSoil?.let { soil ->
                setTransform(
                    eng, soil.rootEntity,
                    bundle.spec.worldPos.x, bundle.spec.worldPos.y, bundle.spec.worldPos.z,
                    0f, bounceScaleXZ, bounceScaleY, bounceScaleXZ
                )
            }

            val plotState = plotById[plotId]
            bundle.activeCropHandle?.let { cropHandle ->
                val stageScale = when (plotState?.visualStage) {
                    1 -> 0.85f + (plotState.growthProgress.coerceIn(0f, 0.35f) / 0.35f) * 0.25f
                    2 -> 0.88f + ((plotState.growthProgress - 0.35f).coerceIn(0f, 0.65f) / 0.65f) * 0.24f
                    3 -> 1.0f + sin(animTimeSec * 3.0f + plotState.gridX) * 0.04f
                    else -> 1f
                }
                val swayYaw = sin(animTimeSec * 1.9f + (plotState?.gridX ?: 0) * 1.3f) * 2.5f
                setTransform(
                    eng, cropHandle.rootEntity,
                    bundle.spec.worldPos.x, bundle.spec.worldPos.y, bundle.spec.worldPos.z,
                    swayYaw,
                    stageScale * bounceScaleXZ,
                    stageScale * bounceScaleY,
                    stageScale * bounceScaleXZ
                )
            }
        }

        // Pulsing golden 3D selection ring
        val selId = currentState.selectedObjectId
        val selRing = selectionRing
        if (selId != null && selRing != null) {
            val spec = WorldSceneRegistry.findById(selId)
            if (spec != null) {
                val pulse = 1.0f + sin(animTimeSec * 4.5f) * 0.045f
                val spanX = ((spec.hitBox.maxX - spec.hitBox.minX) / 1.72f).coerceAtLeast(0.55f)
                val spanZ = ((spec.hitBox.maxZ - spec.hitBox.minZ) / 1.72f).coerceAtLeast(0.55f)
                setTransform(
                    eng, selRing.rootEntity,
                    spec.worldPos.x, 0.06f, spec.worldPos.z,
                    0f, spanX * pulse, 1f, spanZ * pulse
                )
            }
        }

        // Particle burst animation (water droplets / golden sparkles)
        activeBurst?.let { burst ->
            burst.elapsed += dt
            val prog = (burst.elapsed / burst.duration).coerceIn(0f, 1f)
            if (prog >= 1f) {
                scn.removeEntities(burst.handle.entities)
                activeBurst = null
            } else {
                val lift = 0.25f + prog * 1.05f
                val sc = 0.9f + sin(prog * PI.toFloat()) * 0.45f
                setTransform(
                    eng, burst.handle.rootEntity,
                    burst.origin.x, burst.origin.y + lift, burst.origin.z,
                    prog * 140f, sc, sc, sc
                )
            }
        }

        // Animal idle breathing & gentle wandering walk loop inside farm pen
        currentState.animals.forEachIndexed { idx, animal ->
            val handle = dynamicAnimalHandles[animal.id] ?: return@forEachIndexed
            val phase = animTimeSec * 0.95f + idx * 1.9f
            val walkX = sin(phase) * 0.42f
            val walkZ = cos(phase * 0.7f) * 0.28f
            val facing = Math.toDegrees(kotlin.math.atan2(cos(phase).toDouble(), (-sin(phase * 0.7f) * 0.7).toDouble())).toFloat()
            val bobY = kotlin.math.abs(sin(animTimeSec * 4.5f + idx)) * 0.045f
            val scale = 0.96f + sin(animTimeSec * 2.2f + idx) * 0.03f
            setTransform(
                eng, handle.rootEntity,
                animal.homeX + walkX, bobY, animal.homeZ + walkZ,
                facing, scale, scale, scale
            )
        }

        // Vehicle movement & subtle engine/wheel-roll bobbing animation
        currentState.vehicles.forEachIndexed { idx, veh ->
            val handle = dynamicVehicleHandles[veh.type] ?: return@forEachIndexed
            val active = veh.type == currentState.activeVehicleType
            val bounce = if (active && veh.isMoving) kotlin.math.abs(sin(animTimeSec * 14f)) * 0.035f
            else sin(animTimeSec * 2.8f + idx) * 0.008f
            val scale = 0.96f + (veh.level - 1) * 0.03f
            setTransform(
                eng, handle.rootEntity,
                veh.worldX, bounce, veh.worldZ,
                veh.headingDegY, scale, scale, scale
            )
        }

        // Subtle pulse on build-slot placement pads
        if (currentState.pendingBuildType != null) {
            val padPulse = 0.96f + sin(animTimeSec * 4.2f) * 0.05f
            for (slot in WorldExpansionRegistry.buildSlots) {
                buildSlotHandles[slot.slotId]?.let { pad ->
                    setTransform(eng, pad.rootEntity, slot.worldX, 0.02f, slot.worldZ, 0f, padPulse, 1f, padPulse)
                }
            }
        }
    }

    private fun setShadows(eng: Engine, entities: IntArray, cast: Boolean, receive: Boolean) {
        val rm = eng.renderableManager
        for (entity in entities) {
            val inst = rm.getInstance(entity)
            if (inst != 0) {
                rm.setCastShadows(inst, cast)
                rm.setReceiveShadows(inst, receive)
            }
        }
    }

    private fun setTransform(
        eng: Engine,
        entity: Int,
        tx: Float, ty: Float, tz: Float,
        rotDegY: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        val tm = eng.transformManager
        val inst = tm.getInstance(entity)
        if (inst == 0) return

        val rad = Math.toRadians(rotDegY.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()

        // Column-major 4x4 affine matrix
        matrixBuf[0] = c * sx
        matrixBuf[1] = 0f
        matrixBuf[2] = -s * sx
        matrixBuf[3] = 0f

        matrixBuf[4] = 0f
        matrixBuf[5] = sy
        matrixBuf[6] = 0f
        matrixBuf[7] = 0f

        matrixBuf[8] = s * sz
        matrixBuf[9] = 0f
        matrixBuf[10] = c * sz
        matrixBuf[11] = 0f

        matrixBuf[12] = tx
        matrixBuf[13] = ty
        matrixBuf[14] = tz
        matrixBuf[15] = 1f

        tm.setTransform(inst, matrixBuf)
    }

    fun onResume() {
        isResumed = true
        lastFrameNanos = 0L
        if (engine != null) {
            choreographer.postFrameCallback(this)
        }
    }

    fun onPause() {
        isResumed = false
        choreographer.removeFrameCallback(this)
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        isResumed = false
        choreographer.removeFrameCallback(this)
        uiHelper?.detach()
        displayHelper?.detach()

        val eng = engine ?: return
        assetCache?.destroy()
        assetCache = null
        staticHandles.clear()
        plotBundles.clear()
        dynamicBuildingHandles.clear()
        dynamicAnimalHandles.clear()
        dynamicVehicleHandles.clear()
        buildSlotHandles.clear()
        selectionRing = null
        waterParticlePool = null
        sparkleParticlePool = null
        activeBurst = null

        skybox?.let { eng.destroySkybox(it) }
        skybox = null
        indirectLight?.let { eng.destroyIndirectLight(it) }
        indirectLight = null
        if (sunEntity != 0) {
            eng.destroyEntity(sunEntity)
            EntityManager.get().destroy(sunEntity)
            sunEntity = 0
        }
        swapChain?.let { eng.destroySwapChain(it) }
        swapChain = null
        renderer?.let { eng.destroyRenderer(it) }
        renderer = null
        filamentView?.let { eng.destroyView(it) }
        filamentView = null
        scene?.let { eng.destroyScene(it) }
        scene = null
        camera?.let {
            val e = it.entity
            eng.destroyCameraComponent(e)
            EntityManager.get().destroy(e)
        }
        camera = null
        eng.destroy()
        engine = null
    }
}
