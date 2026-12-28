package com.warchess.reborn.ai

import com.warchess.reborn.engine.*

enum class AIPersonality { AGGRESSIVE, TACTICAL, DEFENSIVE, GRANDMASTER }

data class AIConfig(val depth: Int, val personality: AIPersonality, val noise: Float = 0.05f)

class ChessAI(private val engine: ChessEngine) {

    fun findBestMove(config: AIConfig): Move? {
        val safeConfig = config.copy(depth = config.depth.coerceIn(1, 5), noise = config.noise.coerceIn(0f, 1f))
        val moves = engine.legalMoves()
        if (moves.isEmpty()) return null

        var best: Move? = null
        var bestScore = Int.MIN_VALUE
        var alpha = Int.MIN_VALUE
        val beta = Int.MAX_VALUE
        for (move in orderMoves(moves, safeConfig.personality)) {
            val undo = engine.makeMove(move)
            val score = -minimax(safeConfig.depth - 1, -beta, -alpha, safeConfig)
            engine.undoMove(undo)
            if (score > bestScore ||
                (score == bestScore && kotlin.random.Random.nextFloat() < safeConfig.noise)) {
                bestScore = score
                best = move
            }
            if (score > alpha) alpha = score
        }
        return best
    }

    private fun minimax(depth: Int, a: Int, b: Int, config: AIConfig): Int {
        var alpha = a
        val beta = b
        if (depth <= 0) return quiesce(alpha, beta, config)

        val moves = engine.legalMoves()
        if (moves.isEmpty()) {
            return if (engine.isKingInCheck(engine.turn)) -100_000 - depth else 0
        }
        val status = engine.status()
        if (status == GameStatus.DRAW_50MOVE || status == GameStatus.DRAW_INSUFFICIENT) return 0

        var best = Int.MIN_VALUE
        for (move in orderMoves(moves, config.personality)) {
            val undo = engine.makeMove(move)
            val score = -minimax(depth - 1, -beta, -alpha, config)
            engine.undoMove(undo)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    /**
     * Quiescence search must search every legal evasion while in check.
     * Stand-pat evaluation is only valid when the side to move is not in check.
     */
    private fun quiesce(a: Int, b: Int, config: AIConfig, ply: Int = 0): Int {
        val inCheck = engine.isKingInCheck(engine.turn)
        val legal = engine.legalMoves()
        if (legal.isEmpty()) return if (inCheck) -100_000 + ply else 0
        if (ply >= 12) return evaluate(config.personality)

        val status = engine.status()
        if (status == GameStatus.DRAW_50MOVE || status == GameStatus.DRAW_INSUFFICIENT) return 0

        var alpha = a
        val beta = b
        if (!inCheck) {
            val standPat = evaluate(config.personality)
            if (standPat >= beta) return beta
            if (standPat > alpha) alpha = standPat
        }

        val candidates = if (inCheck) {
            legal
        } else {
            legal.filter { it.captured != null || it.promotion != null }
        }

        for (move in orderMoves(candidates, config.personality)) {
            val undo = engine.makeMove(move)
            val score = -quiesce(-beta, -alpha, config, ply + 1)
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
            val value = piece.type.value + pst(piece.type, sq, piece.color)
            score += if (piece.color == turn) value else -value
        }
        val aggression = when (p) {
            AIPersonality.AGGRESSIVE -> 1.15
            AIPersonality.TACTICAL -> 1.05
            AIPersonality.DEFENSIVE -> 0.95
            AIPersonality.GRANDMASTER -> 1.0
        }
        return (score * aggression).toInt()
    }

    private fun pst(type: PieceType, square: Int, color: Color): Int {
        val rank = if (color == Color.WHITE) square / 8 else 7 - square / 8
        val file = square % 8
        val centerDistance = kotlin.math.abs(3.5 - file) + kotlin.math.abs(3.5 - rank)
        return when (type) {
            PieceType.PAWN -> (rank * 6).toInt()
            PieceType.KNIGHT -> ((7 - centerDistance) * 12).toInt()
            PieceType.BISHOP -> ((7 - centerDistance) * 6).toInt()
            PieceType.ROOK -> (rank * 2).toInt()
            PieceType.QUEEN -> ((7 - centerDistance) * 3).toInt()
            PieceType.KING -> -((7 - centerDistance) * 4).toInt()
        }
    }

    private fun orderMoves(moves: List<Move>, personality: AIPersonality): List<Move> =
        moves.sortedByDescending { move ->
            val victim = move.captured?.type?.value ?: 0
            val attacker = move.pieceType.value
            val score = victim * 10 - attacker
            if (personality == AIPersonality.AGGRESSIVE && victim > 0) score + 500 else score
        }
}
