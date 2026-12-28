package com.warchess.reborn.render

import android.content.Context

/**
 * Verifies the procedural fantasy arena assets packaged into the Android app.
 * A missing asset is a deployment error; it must not be described as a completed 3D scene.
 */
object AssetPreloader {

    fun hasGltfBoard(context: Context): Boolean = assetExists(context, "models/board_arena.glb")
    fun hasGltfPieces(context: Context): Boolean = assetExists(context, "models/pieces.glb")

    fun is3DReady(context: Context): Boolean =
        hasGltfBoard(context) && hasGltfPieces(context)

    private fun assetExists(context: Context, path: String): Boolean = try {
        context.assets.open(path).use { it.read() >= 0 }
    } catch (e: Exception) {
        false
    }
}
