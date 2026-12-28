package com.warchess.reborn.engine

/**
 * FEN utilities used by the puzzle system.
 * Kept separate from ChessEngine for clarity and future PGN support.
 */
object FenParser {

    fun parseToEngine(fen: String, engine: ChessEngine): Boolean =
        engine.loadFromFen(fen)

    fun boardString(fen: String): String =
        fen.trim().split(Regex("\\s+")).getOrNull(0) ?: ""

    fun sideToMove(fen: String): Color {
        val parts = fen.trim().split(Regex("\\s+"))
        return if (parts.getOrNull(1) == "b") Color.BLACK else Color.WHITE
    }

    fun validate(fen: String): Boolean {
        val e = ChessEngine()
        return e.loadFromFen(fen)
    }

    fun startPosition(): String =
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
}
