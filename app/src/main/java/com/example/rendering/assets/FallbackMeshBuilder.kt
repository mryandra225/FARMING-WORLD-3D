package com.example.rendering.assets

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Procedural binary glTF 2.0 (.glb) box placeholder builder.
 * Ensures every world object still renders as a genuine shaded 3D mesh via Filament
 * even if an external .glb asset file is missing or fails to decode.
 */
object FallbackMeshBuilder {

    fun createColoredBoxGlb(
        sx: Float,
        sy: Float,
        sz: Float,
        rgba: FloatArray
    ): ByteBuffer {
        val hx = sx * 0.5f
        val hy = sy
        val hz = sz * 0.5f

        val positions = floatArrayOf(
            // +Z
            -hx, 0f, hz,   hx, 0f, hz,   hx, hy, hz,  -hx, hy, hz,
            // -Z
             hx, 0f,-hz,  -hx, 0f,-hz,  -hx, hy,-hz,   hx, hy,-hz,
            // +X
             hx, 0f, hz,   hx, 0f,-hz,   hx, hy,-hz,   hx, hy, hz,
            // -X
            -hx, 0f,-hz,  -hx, 0f, hz,  -hx, hy, hz,  -hx, hy,-hz,
            // +Y
            -hx, hy, hz,   hx, hy, hz,   hx, hy,-hz,  -hx, hy,-hz,
            // -Y
            -hx, 0f,-hz,   hx, 0f,-hz,   hx, 0f, hz,  -hx, 0f, hz
        )
        val normals = floatArrayOf(
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            0f, 0f,-1f,  0f, 0f,-1f,  0f, 0f,-1f,  0f, 0f,-1f,
            1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,
           -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,
            0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f
        )
        val indices = shortArrayOf(
            0,1,2, 0,2,3,
            4,5,6, 4,6,7,
            8,9,10, 8,10,11,
            12,13,14, 12,14,15,
            16,17,18, 16,18,19,
            20,21,22, 20,22,23
        )

        val posBytes = positions.size * 4
        val nrmBytes = normals.size * 4
        val idxBytes = indices.size * 2
        val binLen = ((posBytes + nrmBytes + idxBytes + 3) / 4) * 4

        val r = rgba.getOrElse(0) { 0.6f }
        val g = rgba.getOrElse(1) { 0.6f }
        val b = rgba.getOrElse(2) { 0.6f }
        val a = rgba.getOrElse(3) { 1.0f }

        val jsonStr = """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},"indices":2,"material":0}]}],"materials":[{"pbrMetallicRoughness":{"baseColorFactor":[$r,$g,$b,$a],"metallicFactor":0.0,"roughnessFactor":0.85}}],"buffers":[{"byteLength":$binLen}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":$posBytes,"target":34962},{"buffer":0,"byteOffset":$posBytes,"byteLength":$nrmBytes,"target":34962},{"buffer":0,"byteOffset":${posBytes + nrmBytes},"byteLength":$idxBytes,"target":34963}],"accessors":[{"bufferView":0,"componentType":5126,"count":24,"type":"VEC3","min":[${-hx},0.0,${-hz}],"max":[$hx,$hy,$hz]},{"bufferView":1,"componentType":5126,"count":24,"type":"VEC3"},{"bufferView":2,"componentType":5123,"count":36,"type":"SCALAR","min":[0],"max":[23]}]}"""
        val rawJson = jsonStr.toByteArray(Charsets.UTF_8)
        val paddedJsonLen = ((rawJson.size + 3) / 4) * 4
        val totalLen = 12 + 8 + paddedJsonLen + 8 + binLen

        val out = ByteBuffer.allocateDirect(totalLen).order(ByteOrder.LITTLE_ENDIAN)
        out.putInt(0x46546C67) // glTF
        out.putInt(2)
        out.putInt(totalLen)

        out.putInt(paddedJsonLen)
        out.putInt(0x4E4F534A) // JSON
        out.put(rawJson)
        repeat(paddedJsonLen - rawJson.size) { out.put(' '.code.toByte()) }

        out.putInt(binLen)
        out.putInt(0x004E4942) // BIN
        positions.forEach { out.putFloat(it) }
        normals.forEach { out.putFloat(it) }
        indices.forEach { out.putShort(it) }
        repeat(binLen - (posBytes + nrmBytes + idxBytes)) { out.put(0.toByte()) }

        out.flip()
        return out
    }
}
