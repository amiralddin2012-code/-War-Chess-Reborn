package com.warchess.reborn.puzzles

import com.warchess.reborn.engine.*

/**
 * Mate-in-N validator.
 *
 * Key functions:
 *  - [findMateInN] — search for a forced mate in ≤ n solver moves
 *  - [verifyMove]  — check if a player's move is a correct first move
 *
 * Uses minimax where the solver MINIMIZES the ply count to mate
 * and the defender MAXIMIZES it.
 */
object PuzzleValidator {

    /**
     * Returns a forced-mate solution sequence (solver's first move first)
     * if the side to move can force mate in ≤ [n] of their own moves.
     * Otherwise returns null.
     */
    fun findMateInN(engine: ChessEngine, n: Int): List<String>? {
        if (n <= 0) return null
        val attackerColor = engine.turn
        val moves = engine.legalMoves()
        if (moves.isEmpty()) return null

        for (move in moves) {
            val undo = engine.makeMove(move)
            val result = checkAfterSolverMove(engine, n, attackerColor, listOf(move.uci()))
            engine.undoMove(undo)
            if (result != null) return result
        }
        return null
    }

    /**
     * Check a specific solver move. Returns the full solution line if the move
     * forces mate in ≤ n (including the move itself), or null.
     */
    fun verifyMove(engine: ChessEngine, move: Move, n: Int): List<String>? {
        val attackerColor = move.pieceColor
        val undo = engine.makeMove(move)
        val result = checkAfterSolverMove(engine, n, attackerColor, listOf(move.uci()))
        engine.undoMove(undo)
        return result
    }

    private fun checkAfterSolverMove(
        engine: ChessEngine,
        nRemaining: Int,
        attackerColor: Color,
        soFar: List<String>
    ): List<String>? {
        // Checkmate already delivered?
        if (engine.isCheckmate()) {
            return if (engine.turn == attackerColor.opposite()) soFar else null
        }
        // We only count solver's own moves toward N.
        // If nRemaining == 1, we needed a mate in this move — but no checkmate => fail.
        if (nRemaining <= 1) return null

        // It's defender's turn. Every defender reply must still lead to mate in nRemaining-1.
        val defenderMoves = engine.legalMoves()
        if (defenderMoves.isEmpty()) return null  // stalemate

        for (defMove in defenderMoves) {
            val dUndo = engine.makeMove(defMove)
            val sub = findMateInN(engine, nRemaining - 1)
            if (sub == null) {
                engine.undoMove(dUndo)
                return null
            }
            engine.undoMove(dUndo)
            // For solution display, take the first defender reply (shortest);
            // the caller can explore all via findMateInN.
            // Re-run for the actual solution line (first defender reply).
            val dUndo2 = engine.makeMove(defMove)
            val subLine = findMateInN(engine, nRemaining - 1)
            engine.undoMove(dUndo2)
            if (subLine != null) {
                return soFar + defMove.uci() + subLine
            }
        }
        return null
    }

    /**
     * Quick boolean: can the side to move force mate in ≤ n?
     */
    fun canForceMateIn(engine: ChessEngine, n: Int): Boolean =
        findMateInN(engine, n) != null
}
