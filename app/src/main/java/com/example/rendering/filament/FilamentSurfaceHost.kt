package com.example.rendering.filament

import android.annotation.SuppressLint
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.camera.IsometricCameraState
import com.example.rendering.api.FarmWorldRendererListener
import com.example.rendering.api.RenderSceneState
import com.example.rendering.input.WorldRayPicker

@SuppressLint("ClickableViewAccessibility")
@Composable
fun FilamentSurfaceHost(
    renderState: RenderSceneState,
    listener: FarmWorldRendererListener,
    interactionsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestState by rememberUpdatedState(renderState)
    val latestListener by rememberUpdatedState(listener)
    val latestInteractions by rememberUpdatedState(interactionsEnabled)

    var controller by remember { mutableStateOf<FilamentFarmController?>(null) }

    LaunchedEffect(controller, renderState) {
        controller?.updateState(renderState)
    }

    DisposableEffect(lifecycleOwner, controller) {
        val c = controller ?: return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> c.onResume()
                Lifecycle.Event.ON_PAUSE -> c.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            c.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller?.destroy()
            controller = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val sv = SurfaceView(ctx)
            val farmController = FilamentFarmController(ctx, sv, latestListener)
            controller = farmController
            farmController.start()

            var isScaling = false
            val scaleDetector = ScaleGestureDetector(
                ctx,
                object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                        isScaling = true
                        return true
                    }

                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                        if (!latestInteractions) return false
                        val nextCam = latestState.camera.zoomByScaleFactor(detector.scaleFactor)
                        latestListener.onCameraChanged(nextCam)
                        return true
                    }

                    override fun onScaleEnd(detector: ScaleGestureDetector) {
                        isScaling = false
                    }
                }
            )

            val gestureDetector = GestureDetector(
                ctx,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onDown(e: MotionEvent): Boolean = true

                    override fun onScroll(
                        e1: MotionEvent?,
                        e2: MotionEvent,
                        distanceX: Float,
                        distanceY: Float
                    ): Boolean {
                        if (!latestInteractions || isScaling || e2.pointerCount > 1) return false
                        val nextCam: IsometricCameraState = latestState.camera.panByScreenDelta(
                            deltaX = -distanceX,
                            deltaY = -distanceY,
                            viewportWidth = sv.width.toFloat(),
                            viewportHeight = sv.height.toFloat(),
                            sensitivity = latestState.settings.panSensitivity
                        )
                        latestListener.onCameraChanged(nextCam)
                        return true
                    }

                    override fun onSingleTapUp(e: MotionEvent): Boolean {
                        if (!latestInteractions) return false
                        if (latestState.pendingBuildType != null) {
                            val slot = WorldRayPicker.pickBuildSlot(
                                tapX = e.x,
                                tapY = e.y,
                                viewportWidth = sv.width.toFloat(),
                                viewportHeight = sv.height.toFloat(),
                                camera = latestState.camera
                            )
                            latestListener.onObjectTapped(slot?.let { "slot:${it.slotId}" })
                            return true
                        }
                        val hit = WorldRayPicker.pickObject(
                            tapX = e.x,
                            tapY = e.y,
                            viewportWidth = sv.width.toFloat(),
                            viewportHeight = sv.height.toFloat(),
                            camera = latestState.camera
                        )
                        latestListener.onObjectTapped(hit?.id)
                        return true
                    }
                }
            )

            sv.setOnTouchListener { _, event ->
                scaleDetector.onTouchEvent(event)
                gestureDetector.onTouchEvent(event)
                true
            }
            sv
        }
    )
}
