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
import com.warchess.reborn.R
import com.warchess.reborn.render.CameraController
import com.warchess.reborn.render.FilamentRenderer

/**
 * Owns a real Filament SurfaceView and its frame callback for the lifetime of
 * the Compose node. A tap is translated to a board square; drags orbit the camera.
 */
@Composable
fun FilamentGameView(
    modifier: Modifier = Modifier,
    flipped: Boolean,
    onSquareTap: (Int) -> Unit
) {
    val context = LocalContext.current
    val controller = remember { CameraController() }
    val renderer = remember(context) { FilamentRenderer(context.applicationContext) }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            SurfaceView(viewContext).apply {
                setOnTouchListener { view, event ->
                    controller.onTouchEvent(event)
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            view.setTag(R.id.filament_touch_origin, floatArrayOf(event.x, event.y))
                        }
                        MotionEvent.ACTION_UP -> {
                            val origin = view.getTag(R.id.filament_touch_origin) as? FloatArray
                            if (origin != null &&
                                kotlin.math.abs(event.x - origin[0]) < 14f &&
                                kotlin.math.abs(event.y - origin[1]) < 14f
                            ) {
                                val file = (event.x / view.width.coerceAtLeast(1) * 8).toInt().coerceIn(0, 7)
                                val rank = (event.y / view.height.coerceAtLeast(1) * 8).toInt().coerceIn(0, 7)
                                val actualFile = if (flipped) 7 - file else file
                                val actualRank = if (flipped) rank else 7 - rank
                                onSquareTap(actualRank * 8 + actualFile)
                            }
                            view.setTag(R.id.filament_touch_origin, null)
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

    DisposableEffect(renderer) {
        val choreographer = Choreographer.getInstance()
        var active = true
        lateinit var callback: Choreographer.FrameCallback
        callback = Choreographer.FrameCallback { frameTimeNanos ->
            if (active) {
                renderer.renderFrame(frameTimeNanos)
                choreographer.postFrameCallback(callback)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose {
            active = false
            choreographer.removeFrameCallback(callback)
            renderer.destroy()
        }
    }
}
