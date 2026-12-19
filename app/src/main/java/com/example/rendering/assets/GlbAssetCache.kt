package com.example.rendering.assets

import android.content.Context
import com.example.rendering.api.AssetSource
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import java.nio.ByteBuffer

data class LoadedModelHandle(
    val rootEntity: Int,
    val entities: IntArray,
    val source: AssetSource
)

/**
 * Caches Filament glTF/GLB buffers and shares GPU assets across instances to keep
 * memory and draw overhead low on mid-range Android devices.
 */
class GlbAssetCache(
    private val context: Context,
    engine: Engine
) {
    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine)

    private val rawBuffers = mutableMapOf<String, ByteBuffer?>()
    private val baseAssets = mutableMapOf<String, FilamentAsset>()
    private val primaryConsumed = mutableSetOf<String>()
    private val extraAssets = mutableListOf<FilamentAsset>()

    fun spawnModel(
        modelName: String,
        fallbackSize: Triple<Float, Float, Float> = Triple(1.0f, 1.0f, 1.0f),
        fallbackColorRgba: FloatArray = floatArrayOf(0.55f, 0.52f, 0.45f, 1f)
    ): LoadedModelHandle? {
        val baseAsset = getOrLoadBaseAsset(modelName)
        if (baseAsset != null) {
            if (!primaryConsumed.contains(modelName)) {
                primaryConsumed.add(modelName)
                return LoadedModelHandle(
                    rootEntity = baseAsset.root,
                    entities = baseAsset.entities,
                    source = AssetSource.GLB
                )
            }
            val instance = assetLoader.createInstance(baseAsset)
            if (instance != null) {
                return LoadedModelHandle(
                    rootEntity = instance.root,
                    entities = instance.entities,
                    source = AssetSource.GLB
                )
            }
            // Fallback to cloning from raw buffer if asset doesn't expose extra instance
            val buf = rawBuffers[modelName]
            if (buf != null) {
                val clone = assetLoader.createAsset(buf.duplicate())
                if (clone != null) {
                    resourceLoader.loadResources(clone)
                    clone.releaseSourceData()
                    extraAssets.add(clone)
                    return LoadedModelHandle(
                        rootEntity = clone.root,
                        entities = clone.entities,
                        source = AssetSource.GLB
                    )
                }
            }
        }

        // Genuine 3D procedural placeholder mesh when GLB asset is missing
        val fallbackBuf = FallbackMeshBuilder.createColoredBoxGlb(
            sx = fallbackSize.first,
            sy = fallbackSize.second,
            sz = fallbackSize.third,
            rgba = fallbackColorRgba
        )
        val fallbackAsset = assetLoader.createAsset(fallbackBuf) ?: return null
        resourceLoader.loadResources(fallbackAsset)
        fallbackAsset.releaseSourceData()
        extraAssets.add(fallbackAsset)
        return LoadedModelHandle(
            rootEntity = fallbackAsset.root,
            entities = fallbackAsset.entities,
            source = AssetSource.PLACEHOLDER
        )
    }

    private fun getOrLoadBaseAsset(modelName: String): FilamentAsset? {
        baseAssets[modelName]?.let { return it }
        if (rawBuffers.containsKey(modelName) && rawBuffers[modelName] == null) {
            return null
        }
        val buf = readAssetBuffer("models/$modelName.glb")
        rawBuffers[modelName] = buf
        if (buf == null) return null

        return try {
            val asset = assetLoader.createAsset(buf.duplicate())
            if (asset != null) {
                resourceLoader.loadResources(asset)
                asset.releaseSourceData()
                baseAssets[modelName] = asset
            }
            asset
        } catch (_: Throwable) {
            rawBuffers[modelName] = null
            null
        }
    }

    private fun readAssetBuffer(assetPath: String): ByteBuffer? {
        return try {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                flip()
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun destroy() {
        extraAssets.forEach { assetLoader.destroyAsset(it) }
        extraAssets.clear()
        baseAssets.values.forEach { assetLoader.destroyAsset(it) }
        baseAssets.clear()
        primaryConsumed.clear()
        rawBuffers.clear()
        resourceLoader.destroy()
        assetLoader.destroy()
        materialProvider.destroy()
    }
}
