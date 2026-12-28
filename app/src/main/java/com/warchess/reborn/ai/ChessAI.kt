package com.warchess.reborn.ai

import com.warchess.reborn.engine.*

enum class AIPersonality { AGGRESSIVE, TACTICAL, DEFENSIVE, GRANDMASTER }

data class AIConfig(val depth: Int, val personality: AIPersonality, val noise: Float = 0.05f)

class ChessAI(private val engine: ChessEngine) {

    fun findBestMove(config: AIConfig): Move? {
        val moves = engine.legalMoves()
        if (moves.isEmpty()) return null
        var best: Move? = null
        var bestScore = Int.MIN_VALUE
        var alpha = Int.MIN_VALUE
        val beta = Int.MAX_VALUE
        for (m in orderMoves(moves, config.personality)) {
            val undo = engine.makeMove(m)
            val score = -minimax(config.depth - 1, -beta, -alpha, config)
            engine.undoMove(undo)
            if (score > bestScore || (score == bestScore && kotlin.random.Random.nextFloat() < config.noise)) {
                bestScore = score; best = m
            }
            if (score > alpha) alpha = score
        }
        return best
    }

    private fun minimax(depth: Int, a: Int, b: Int, config: AIConfig): Int {
        var alpha = a; val beta = b
        if (depth <= 0) return quiesce(alpha, beta, config)
        val moves = engine.legalMoves()
        if (moves.isEmpty()) {
            return if (engine.isKingInCheck(engine.turn)) -100000 - depth else 0
        }
        var best = Int.MIN_VALUE
        for (m in orderMoves(moves, config.personality)) {
            val undo = engine.makeMove(m)
            val score = -minimax(depth - 1, -beta, -alpha, config)
            engine.undoMove(undo)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun quiesce(a: Int, b: Int, config: AIConfig): Int {
        var alpha = a; val beta = b
        val stand = evaluate(config.personality)
        if (stand >= beta) return beta
        if (stand > alpha) alpha = stand
        val captures = engine.legalMoves().filter { it.captured != null || it.promotion != null }
        for (m in captures) {
            val undo = engine.makeMove(m)
            val score = -quiesce(-beta, -alpha, config)
            engine.undoMove(undo)
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun evaluate(p: AIPersonality): Int {
        var score = 0
        val turn = engine.turn
        for (sq in 0..63) {
            val piece = engine.pieceAt(sq) ?: continue
            val v = piece.type.value + pst(piece.type, sq, piece.color)
            score += if (piece.color == turn) v else -v
        }
        val agg = when (p) {
            AIPersonality.AGGRESSIVE -> 1.15
            AIPersonality.TACTICAL -> 1.05
            AIPersonality.DEFENSIVE -> 0.95
            AIPersonality.GRANDMASTER -> 1.0
        }
        return (score * agg).toInt()
    }

    private fun pst(t: PieceType, sq: Int, c: Color): Int {
        val rank = if (c == Color.WHITE) sq / 8 else 7 - sq / 8
        val file = sq % 8
        val cd = kotlin.math.abs(3.5 - file) + kotlin.math.abs(3.5 - rank)
        return when (t) {
            PieceType.PAWN -> (rank * 6).toInt()
            PieceType.KNIGHT -> ((7 - cd) * 12).toInt()
            PieceType.BISHOP -> ((7 - cd) * 6).toInt()
            PieceType.ROOK -> (rank * 2).toInt()
            PieceType.QUEEN -> ((7 - cd) * 3).toInt()
            PieceType.KING -> -((7 - cd) * 4).toInt()
        }
    }

    private fun orderMoves(moves: List<Move>, p: AIPersonality): List<Move> {
        return moves.sortedByDescending { m ->
            val victim = m.captured?.type?.value ?: 0
            val attacker = m.pieceType.value
            val score = victim * 10 - attacker
            if (p == AIPersonality.AGGRESSIVE && victim > 0) score + 500 else score
        }
    }
}
