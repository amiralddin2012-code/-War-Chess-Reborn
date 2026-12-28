package com.warchess.core.engine

import com.warchess.reborn.engine.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class ChessEngineTest {
    @Test fun initialPositionHasTwentyLegalMoves() {
        val engine = ChessEngine()
        assertEquals(20, engine.legalMoves().size)
    }
    @Test fun bothSidesGenerateLegalMovesWithoutChangingTurn() {
        val engine = ChessEngine()
        assertEquals(20, engine.legalMovesFor(Color.BLACK).size)
        assertEquals(Color.WHITE, engine.turn)
        assertEquals(20, engine.legalMovesFor(Color.WHITE).size)
    }
    @Test fun uciParserRejectsInvalidSuffixes() {
        val engine = ChessEngine()
        assertEquals(null, Move.parseUci("b1c3x", engine))
        assertNotNull(Move.parseUci("b1c3", engine))
    }
    @Test fun rejectsFenWithMissingCastlingRook() {
        assertFalse(ChessEngine().loadFromFen("4k3/8/8/8/8/8/8/4K3 w K - 0 1"))
    }
}
