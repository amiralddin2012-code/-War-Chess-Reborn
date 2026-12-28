package com.warchess.core.engine

import com.warchess.reborn.engine.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChessEngineTest {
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

    @Test fun rejectsIllegalMoveWithoutChangingPosition() {
        val engine = ChessEngine()
        val before = (0..63).map { engine.pieceAt(it) }
        assertFalse(engine.playMove(Move(12, 28, PieceType.PAWN, Color.BLACK)))
        assertEquals(before, (0..63).map { engine.pieceAt(it) })
        assertEquals(Color.WHITE, engine.turn)
    }

    @Test fun castlingMovesKingAndRookAndCanBeUndone() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"))
        val castle = Move.parseUci("e1g1", engine)
        assertNotNull(castle)
        assertTrue(engine.playMove(castle))
        assertEquals(PieceType.KING, engine.pieceAt(6)?.type)
        assertEquals(PieceType.ROOK, engine.pieceAt(5)?.type)
        assertNull(engine.pieceAt(7))
        assertTrue(engine.undoLastMove())
        assertEquals(PieceType.KING, engine.pieceAt(4)?.type)
        assertEquals(PieceType.ROOK, engine.pieceAt(7)?.type)
    }

    @Test fun enPassantRemovesTheCapturedPawn() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1"))
        val move = Move.parseUci("e5d6", engine)
        assertNotNull(move)
        assertTrue(move.isEnPassant)
        assertTrue(engine.playMove(move))
        assertEquals(PieceType.PAWN, engine.pieceAt(43)?.type)
        assertNull(engine.pieceAt(35))
    }

    @Test fun promotionUciSelectsRequestedPiece() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1"))
        val move = Move.parseUci("a7a8n", engine)
        assertNotNull(move)
        assertEquals(PieceType.KNIGHT, move.promotion)
        assertTrue(engine.playMove(move))
        assertEquals(PieceType.KNIGHT, engine.pieceAt(56)?.type)
    }

    @Test fun kiwipetePositionMatchesReferencePerft() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("r3k2r/p1ppqpb1/bn2pnp1/2pPp3/1p2P3/2N2N2/PPQBBPPP/R3K2R w KQkq - 0 1"))
        assertEquals(48L, perft(engine, 1))
        assertEquals(2039L, perft(engine, 2))
    }
}
