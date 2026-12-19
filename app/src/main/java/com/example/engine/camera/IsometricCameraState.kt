package com.example.engine.camera

import com.example.core.math.Ray
import com.example.core.math.Vec3
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Kotlin orthographic isometric camera model.
 * Keeps camera math completely independent from Filament so panning, zooming,
 * bounds clamping, and touch ray generation are 100% unit-testable.
 */
data class IsometricCameraState(
    val targetX: Float = -0.2f,
    val targetZ: Float = 0.4f,
    val zoom: Float = 1.05f,
    val yawDeg: Float = 45f,
    val pitchDeg: Float = 35.264f,
    val distance: Float = 26f,
    val baseOrthoHalfHeight: Float = 5.4f,
    val minZoom: Float = 0.65f,
    val maxZoom: Float = 2.45f,
    val minTargetX: Float = -5.5f,
    val maxTargetX: Float = 5.5f,
    val minTargetZ: Float = -4.5f,
    val maxTargetZ: Float = 4.5f
) {
    val orthoHalfHeight: Float
        get() = baseOrthoHalfHeight / zoom

    fun orthoHalfWidth(aspect: Float): Float = orthoHalfHeight * aspect.coerceAtLeast(0.5f)

    /** Camera world position looking down toward (targetX, 0, targetZ). */
    fun eyePosition(): Vec3 {
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val horiz = distance * cos(pitchRad)
        val eyeX = targetX + (horiz * sin(yawRad)).toFloat()
        val eyeY = (distance * sin(pitchRad)).toFloat()
        val eyeZ = targetZ + (horiz * cos(yawRad)).toFloat()
        return Vec3(eyeX, eyeY, eyeZ)
    }

    fun targetPosition(): Vec3 = Vec3(targetX, 0f, targetZ)

    /** Unit vector from camera eye toward target. */
    fun forward(): Vec3 = (targetPosition() - eyePosition()).normalized()

    /** Unit right vector lying strictly horizontal in XZ plane. */
    fun right(): Vec3 = forward().cross(Vec3(0f, 1f, 0f)).normalized()

    /** Camera true screen-up vector orthogonal to forward and right. */
    fun up(): Vec3 = right().cross(forward()).normalized()

    /** Moves the camera target using 1-finger screen drag delta in pixels. */
    fun panByScreenDelta(
        deltaX: Float,
        deltaY: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        sensitivity: Float = 1.0f
    ): IsometricCameraState {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return this
        val aspect = viewportWidth / viewportHeight
        val worldUnitsPerPxX = (orthoHalfWidth(aspect) * 2f) / viewportWidth
        val worldUnitsPerPxY = (orthoHalfHeight * 2f) / viewportHeight

        val r = right()
        val fwd = forward()
        val groundForward = Vec3(fwd.x, 0f, fwd.z).normalized()
        val pitchFactor = sin(Math.toRadians(pitchDeg.toDouble())).toFloat().coerceAtLeast(0.35f)

        // Dragging right moves world right -> camera target moves left
        val moveRight = -deltaX * worldUnitsPerPxX * sensitivity
        // Dragging down pulls world down -> camera target moves toward +groundForward
        val moveForward = (deltaY * worldUnitsPerPxY / pitchFactor) * sensitivity

        val newX = (targetX + r.x * moveRight + groundForward.x * moveForward).coerceIn(minTargetX, maxTargetX)
        val newZ = (targetZ + r.z * moveRight + groundForward.z * moveForward).coerceIn(minTargetZ, maxTargetZ)
        return copy(targetX = newX, targetZ = newZ)
    }

    fun zoomByScaleFactor(scaleFactor: Float): IsometricCameraState {
        val nextZoom = (zoom * scaleFactor).coerceIn(minZoom, maxZoom)
        return copy(zoom = nextZoom)
    }

    fun focusOn(x: Float, z: Float): IsometricCameraState = copy(
        targetX = x.coerceIn(minTargetX, maxTargetX),
        targetZ = z.coerceIn(minTargetZ, maxTargetZ)
    )

    /**
     * Generates an exact orthographic picking ray from screen pixel coordinates `(px, py)`.
     */
    fun screenPointToWorldRay(
        px: Float,
        py: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): Ray {
        val aspect = if (viewportHeight > 0f) viewportWidth / viewportHeight else 16f / 9f
        val ndcX = (px / viewportWidth.coerceAtLeast(1f)) * 2f - 1f
        val ndcY = 1f - (py / viewportHeight.coerceAtLeast(1f)) * 2f

        val offsetRight = ndcX * orthoHalfWidth(aspect)
        val offsetUp = ndcY * orthoHalfHeight

        val origin = eyePosition() + right() * offsetRight + up() * offsetUp
        return Ray(origin = origin, direction = forward())
    }
}
