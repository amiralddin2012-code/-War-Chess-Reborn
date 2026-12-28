package com.warchess.core.engine

import com.warchess.reborn.engine.*
import kotlin.test.Test
import kotlin.test.assertEquals

class PerftTest {
    private fun perft(engine: ChessEngine, depth: Int): Long {
        if (depth == 0) return 1L
        var nodes = 0L
        for (move in engine.legalMoves()) {
            val undo = engine.makeMove(move)
            nodes += perft(engine, depth - 1)
            engine.undoMove(undo)
        }
        return nodes
    }

    @Test
    fun initialPositionPerftDepthOneThroughThree() {
        val engine = ChessEngine()
        assertEquals(20L, perft(engine, 1))
        assertEquals(400L, perft(engine, 2))
        assertEquals(8902L, perft(engine, 3))
    }
}
