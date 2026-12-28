package com.warchess.reborn.render

import android.content.Context

/**
 * Checks availability of optional 3D assets.
 * If missing, the app uses Canvas 2.5D instead.
 */
object AssetPreloader {

    fun hasGltfBoard(context: Context): Boolean = assetExists(context, "models/board_arena.glb")
    fun hasGltfPieces(context: Context): Boolean = assetExists(context, "models/pieces.glb")

    fun is3DReady(context: Context): Boolean =
        hasGltfBoard(context) && hasGltfPieces(context)

    private fun assetExists(context: Context, path: String): Boolean = try {
        context.assets.open(path).use { true }
    } catch (e: Exception) { false }
}
