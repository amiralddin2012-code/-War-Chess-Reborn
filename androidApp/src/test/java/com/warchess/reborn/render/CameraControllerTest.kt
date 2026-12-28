package com.warchess.reborn.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class CameraControllerTest {

    @Test
    fun defaultOrbitCameraKeepsConfiguredDistanceFromTarget() {
        val camera = CameraController()
        val eye = camera.computeEye()

        assertEquals(6, eye.size)
        val distance = sqrt(
            eye[0] * eye[0] +
                (eye[1] - eye[4]) * (eye[1] - eye[4]) +
                eye[2] * eye[2]
        )
        assertEquals(camera.distance.toDouble(), distance.toDouble(), 0.0001)
        assertEquals(0f, eye[3], 0f)
        assertEquals(0.28f, eye[4], 0f)
        assertEquals(0f, eye[5], 0f)
    }

    @Test
    fun centerPixelRayHitsTheBoardCenterInsteadOfUsingViewportGridMath() {
        val camera = CameraController()

        assertEquals(36, camera.screenToSquare(400f, 400f, 800, 800))
    }

    @Test
    fun boardPickingRejectsPixelsOutsideTheSurface() {
        val camera = CameraController()

        assertEquals(null, camera.screenToSquare(-1f, 400f, 800, 800))
        assertEquals(null, camera.screenToSquare(400f, 800f, 800, 800))
    }

    @Test
    fun azimuthRotatesCameraAroundBoardWithoutChangingOrbitRadius() {
        val camera = CameraController()
        camera.azimuth = (Math.PI / 2.0).toFloat()

        val eye = camera.computeEye()
        val distance = sqrt(
            eye[0] * eye[0] +
                (eye[1] - eye[4]) * (eye[1] - eye[4]) +
                eye[2] * eye[2]
        )

        assertTrue(kotlin.math.abs(eye[0]) < 0.0001f)
        assertTrue(eye[2] > 0f)
        assertEquals(camera.distance.toDouble(), distance.toDouble(), 0.0001)
    }
}
