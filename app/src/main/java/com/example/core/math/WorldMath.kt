package com.example.core.math

import kotlin.math.sqrt

data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
) {
    operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        x = y * other.z - z * other.y,
        y = z * other.x - x * other.z,
        z = x * other.y - y * other.x
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 0f)
    }
}

data class GridCoord(val x: Int, val z: Int)

data class Aabb(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
) {
    companion object {
        fun fromCenterAndSize(cx: Float, baseY: Float, cz: Float, sx: Float, sy: Float, sz: Float): Aabb {
            val hx = sx * 0.5f
            val hz = sz * 0.5f
            return Aabb(
                minX = cx - hx,
                minY = baseY,
                minZ = cz - hz,
                maxX = cx + hx,
                maxY = baseY + sy,
                maxZ = cz + hz
            )
        }
    }
}

data class Ray(
    val origin: Vec3,
    val direction: Vec3
)

object RayMath {
    /**
     * Analytic slab intersection between a ray and an axis-aligned bounding box.
     * Returns distance `t >= 0` on hit, or `null` if no intersection.
     */
    fun intersectAabb(ray: Ray, box: Aabb): Float? {
        var tMin = 0f
        var tMax = Float.POSITIVE_INFINITY

        fun checkAxis(origin: Float, dir: Float, minB: Float, maxB: Float): Boolean {
            if (kotlin.math.abs(dir) < 1e-7f) {
                return origin in minB..maxB
            }
            val invD = 1f / dir
            var t1 = (minB - origin) * invD
            var t2 = (maxB - origin) * invD
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
            }
            if (t1 > tMin) tMin = t1
            if (t2 < tMax) tMax = t2
            return tMin <= tMax
        }

        if (!checkAxis(ray.origin.x, ray.direction.x, box.minX, box.maxX)) return null
        if (!checkAxis(ray.origin.y, ray.direction.y, box.minY, box.maxY)) return null
        if (!checkAxis(ray.origin.z, ray.direction.z, box.minZ, box.maxZ)) return null
        return if (tMin >= 0f) tMin else null
    }

    /**
     * Intersection between ray and horizontal plane y = planeY.
     */
    fun intersectHorizontalPlane(ray: Ray, planeY: Float = 0f): Vec3? {
        if (kotlin.math.abs(ray.direction.y) < 1e-6f) return null
        val t = (planeY - ray.origin.y) / ray.direction.y
        if (t < 0f) return null
        return ray.origin + ray.direction * t
    }
}
