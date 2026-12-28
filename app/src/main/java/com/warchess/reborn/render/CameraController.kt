package com.warchess.reborn.render

import android.view.MotionEvent
import kotlin.math.cos
import kotlin.math.sin

/**
 * Orbit + pinch-zoom controller for Filament camera.
 * Angles in radians; distance in world units.
 */
class CameraController {

    var azimuth: Float = 0f
    var elevation: Float = 0.6f    // 0 = top-down, pi/2 = horizon
    var distance: Float = 9f
    var targetX = 0f
    var targetZ = 0f

    private var lastX = 0f
    private var lastY = 0f
    private var lastDistance = 0f

    fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x; lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount == 1) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    azimuth -= dx * 0.005f
                    elevation = (elevation + dy * 0.005f).coerceIn(0.2f, 1.4f)
                    lastX = event.x; lastY = event.y
                } else if (event.pointerCount == 2) {
                    val d = distanceBetween(event)
                    if (lastDistance > 0f) {
                        val ratio = lastDistance / d
                        distance = (distance * ratio).coerceIn(4f, 18f)
                    }
                    lastDistance = d
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> lastDistance = 0f
        }
        return true
    }

    private fun distanceBetween(e: MotionEvent): Float {
        if (e.pointerCount < 2) return 0f
        val dx = e.getX(0) - e.getX(1)
        val dy = e.getY(0) - e.getY(1)
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    /** Returns (eyeX, eyeY, eyeZ, targetX, targetY, targetZ) */
    fun computeEye(): FloatArray {
        val cx = targetX + cos(azimuth) * cos(elevation) * distance
        val cy = sin(elevation) * distance
        val cz = targetZ + sin(azimuth) * cos(elevation) * distance
        return floatArrayOf(cx, cy, cz, targetX, 0f, targetZ)
    }
}
