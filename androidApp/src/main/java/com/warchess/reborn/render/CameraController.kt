package com.warchess.reborn.render

import android.view.MotionEvent
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Orbit + pinch-zoom controller and perspective-correct board picking.
 * Angles are radians; distance is in world units.
 */
class CameraController {
    var azimuth: Float = 0f
    var elevation: Float = 0.6f
    var distance: Float = 9f
    var targetX = 0f
    var targetZ = 0f
    private var flipped = false

    private var lastX = 0f
    private var lastY = 0f
    private var lastDistance = 0f

    fun setFlipped(value: Boolean) { flipped = value }

    /** Balanced cinematic angle for viewing the armies and arena landmarks. */
    fun setCinematicView() {
        azimuth = 0f
        elevation = 0.48f
        distance = 8f
        targetX = 0f
        targetZ = 0f
    }

    /** Higher tactical angle that makes the full 8x8 board easier to read. */
    fun setTacticalView() {
        azimuth = 0f
        elevation = 1.18f
        distance = 10f
        targetX = 0f
        targetZ = 0f
    }

    fun rotateQuarterTurn() {
        azimuth += (Math.PI / 2.0).toFloat()
    }

    fun resetView() {
        azimuth = 0f
        elevation = 0.6f
        distance = 9f
        targetX = 0f
        targetZ = 0f
    }

    fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount == 1) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    azimuth -= dx * 0.005f
                    elevation = (elevation + dy * 0.005f).coerceIn(0.2f, 1.4f)
                    lastX = event.x
                    lastY = event.y
                } else if (event.pointerCount == 2) {
                    val d = distanceBetween(event)
                    if (lastDistance > 0f && d > 0f) {
                        distance = (distance * lastDistance / d).coerceIn(4f, 18f)
                    }
                    lastDistance = d
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remaining = if (event.actionIndex == 0) 1 else 0
                lastX = event.getX(remaining)
                lastY = event.getY(remaining)
                lastDistance = 0f
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> lastDistance = 0f
        }
        return true
    }

    /**
     * Casts a camera ray through the tapped pixel onto the actual board plane.
     * Returns null when the ray misses the playable 8x8 area.
     */
    fun screenToSquare(x: Float, y: Float, width: Int, height: Int): Int? {
        if (width <= 0 || height <= 0 || x < 0f || y < 0f || x >= width || y >= height) return null

        val eye = computeEye()
        val forward = normalize(
            targetX - eye[0], BOARD_HEIGHT - eye[1], targetZ - eye[2]
        )
        val right = normalize(
            -forward[2],
            0f,
            forward[0]
        )
        val cameraUp = normalize(
            right[1] * forward[2] - right[2] * forward[1],
            right[2] * forward[0] - right[0] * forward[2],
            right[0] * forward[1] - right[1] * forward[0]
        )

        val ndcX = (2f * x / width) - 1f
        val ndcY = 1f - (2f * y / height)
        val halfFovTangent = tan(Math.toRadians(VERTICAL_FOV_DEGREES / 2.0)).toFloat()
        val aspect = width.toFloat() / height.toFloat()
        val ray = normalize(
            forward[0] + right[0] * ndcX * halfFovTangent * aspect + cameraUp[0] * ndcY * halfFovTangent,
            forward[1] + right[1] * ndcX * halfFovTangent * aspect + cameraUp[1] * ndcY * halfFovTangent,
            forward[2] + right[2] * ndcX * halfFovTangent * aspect + cameraUp[2] * ndcY * halfFovTangent
        )
        if (kotlin.math.abs(ray[1]) < 0.00001f) return null

        val distanceToBoard = (BOARD_HEIGHT - eye[1]) / ray[1]
        if (distanceToBoard <= 0f) return null
        val hitX = eye[0] + ray[0] * distanceToBoard
        val hitZ = eye[2] + ray[2] * distanceToBoard
        if (hitX < -4f || hitX >= 4f || hitZ < -4f || hitZ >= 4f) return null

        val file = floor(hitX + 4f).toInt()
        val rank = floor(hitZ + 4f).toInt()
        if (file !in 0..7 || rank !in 0..7) return null
        return rank * 8 + file
    }

    private fun normalize(x: Float, y: Float, z: Float): FloatArray {
        val length = sqrt(x * x + y * y + z * z).coerceAtLeast(0.000001f)
        return floatArrayOf(x / length, y / length, z / length)
    }

    private fun distanceBetween(e: MotionEvent): Float {
        if (e.pointerCount < 2) return 0f
        val dx = e.getX(0) - e.getX(1)
        val dy = e.getY(0) - e.getY(1)
        return sqrt(dx * dx + dy * dy)
    }

    /** Returns eye and target coordinates for Filament Camera.lookAt. */
    fun computeEye(): FloatArray {
        val viewAzimuth = azimuth + if (flipped) Math.PI.toFloat() else 0f
        val cx = targetX + cos(viewAzimuth) * cos(elevation) * distance
        val cy = BOARD_HEIGHT + sin(elevation) * distance
        val cz = targetZ + sin(viewAzimuth) * cos(elevation) * distance
        return floatArrayOf(cx, cy, cz, targetX, BOARD_HEIGHT, targetZ)
    }

    private companion object {
        const val VERTICAL_FOV_DEGREES = 45.0
        const val BOARD_HEIGHT = 0.28f
    }
}
