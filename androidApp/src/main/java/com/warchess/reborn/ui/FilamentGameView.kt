package com.warchess.reborn.ui

import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.warchess.reborn.R
import com.warchess.reborn.render.CameraController
import com.warchess.reborn.render.FilamentRenderer

/** Lifecycle-aware Filament surface. Taps select squares; drags orbit and pinch zooms. */
@Composable
fun FilamentGameView(
    modifier: Modifier = Modifier,
    flipped: Boolean,
    onSquareTap: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember { CameraController() }
    val renderer = remember(context) { FilamentRenderer(context.applicationContext) }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            SurfaceView(viewContext).apply {
                setOnTouchListener { target, event ->
                    controller.onTouchEvent(event)
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            target.setTag(R.id.filament_touch_origin, floatArrayOf(event.x, event.y))
                        }
                        MotionEvent.ACTION_UP -> {
                            val origin = target.getTag(R.id.filament_touch_origin) as? FloatArray
                            if (origin != null &&
                                kotlin.math.abs(event.x - origin[0]) < 14f &&
                                kotlin.math.abs(event.y - origin[1]) < 14f
                            ) {
                                val file = (event.x / target.width.coerceAtLeast(1) * 8).toInt().coerceIn(0, 7)
                                val rank = (event.y / target.height.coerceAtLeast(1) * 8).toInt().coerceIn(0, 7)
                                val boardFile = if (flipped) 7 - file else file
                                val boardRank = if (flipped) rank else 7 - rank
                                onSquareTap(boardRank * 8 + boardFile)
                            }
                            target.setTag(R.id.filament_touch_origin, null)
                        }
                    }
                    true
                }
                renderer.setCameraController(controller)
                renderer.initialize(this)
            }
        },
        onRelease = { renderer.destroy() }
    )

    DisposableEffect(renderer, lifecycleOwner) {
        val choreographer = Choreographer.getInstance()
        var running = false
        lateinit var frameCallback: Choreographer.FrameCallback
        frameCallback = Choreographer.FrameCallback { frameTimeNanos ->
            if (running) {
                renderer.renderFrame(frameTimeNanos)
                choreographer.postFrameCallback(frameCallback)
            }
        }
        fun startRendering() {
            if (!running) {
                running = true
                choreographer.postFrameCallback(frameCallback)
            }
        }
        fun stopRendering() {
            if (running) {
                running = false
                choreographer.removeFrameCallback(frameCallback)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> startRendering()
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> stopRendering()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startRendering()
        }
        onDispose {
            stopRendering()
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderer.destroy()
        }
    }
}
