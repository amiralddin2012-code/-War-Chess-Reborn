package com.warchess.reborn.engine

enum class PieceType(val symbol: String, val value: Int) {
    PAWN("♟", 100), KNIGHT("♞", 320), BISHOP("♝", 330),
    ROOK("♜", 500), QUEEN("♛", 900), KING("♚", 20000)
}

enum class Color {
    WHITE, BLACK;
    fun opposite() = if (this == WHITE) BLACK else WHITE
}

data class Piece(
    val type: PieceType,
    val color: Color,
    var square: Int
)

data class Move(
    val from: Int,
    val to: Int,
    val pieceType: PieceType,
    val pieceColor: Color,
    val captured: Piece? = null,
    val isCastle: Boolean = false,
    val isEnPassant: Boolean = false,
    val promotion: PieceType? = null
) {
    fun uci(): String {
        val files = "abcdefgh"
        val fromStr = "${files[from % 8]}${from / 8 + 1}"
        val toStr = "${files[to % 8]}${to / 8 + 1}"
        val p = when (promotion) {
            PieceType.QUEEN -> "q"; PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"; PieceType.KNIGHT -> "n"
            else -> ""
        }
        return "$fromStr$toStr$p"
    }

    companion object {
        fun parseUci(uci: String, engine: ChessEngine): Move? {
            if (uci.length != 4 && uci.length != 5) return null
            val files = "abcdefgh"
            val fromFile = files.indexOf(uci[0])
            val fromRank = uci[1] - '1'
            val toFile = files.indexOf(uci[2])
            val toRank = uci[3] - '1'
            if (fromFile < 0 || fromRank !in 0..7 || toFile < 0 || toRank !in 0..7) return null
            val from = fromRank * 8 + fromFile
            val to = toRank * 8 + toFile
            val promo = if (uci.length == 5) when (uci[4]) {
                'q' -> PieceType.QUEEN
                'r' -> PieceType.ROOK
                'b' -> PieceType.BISHOP
                'n' -> PieceType.KNIGHT
                else -> return null
            } else null
            return engine.legalMovesFrom(from).firstOrNull { it.to == to && it.promotion == promo }
        }
    }
}

internal data class BoardSnapshot(
    val squares: Array<Piece?>,
    val turn: Color,
    val castlingRights: Int,
    val enPassantSquare: Int,
    val halfMoveClock: Int,
    val fullMoveNumber: Int
)

internal data class UndoInfo(val snapshot: BoardSnapshot, val move: Move)

enum class GameStatus { ONGOING, CHECK, CHECKMATE, STALEMATE, DRAW_50MOVE, DRAW_INSUFFICIENT }
