package com.warchess.reborn.engine

import com.warchess.reborn.puzzles.PuzzleLibrary
import com.warchess.reborn.puzzles.PuzzleValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun initialPositionHasTwentyLegalMoves() {
        assertEquals(20, ChessEngine().legalMoves().size)
    }

    @Test
    fun knightUsesCorrectBoardCoordinates() {
        val engine = ChessEngine()
        assertEquals(setOf(16, 18), engine.legalMovesFrom(1).map { it.to }.toSet())
    }

    @Test
    fun legalMovesForSupportsBothColorsWithoutChangingTheTurn() {
        val engine = ChessEngine()
        assertEquals(20, engine.legalMovesFor(Color.BLACK).size)
        assertEquals(Color.WHITE, engine.turn)
        assertEquals(20, engine.legalMovesFor(Color.WHITE).size)
        assertEquals(Color.WHITE, engine.turn)
    }

    @Test
    fun uciParserRejectsInvalidPromotionSuffixesAndExtraCharacters() {
        val engine = ChessEngine()
        assertEquals(null, Move.parseUci("b1c3x", engine))
        assertEquals(null, Move.parseUci("b1c3extra", engine))
        assertNotNull(Move.parseUci("b1c3", engine))
    }

    @Test
    fun bishopSlidesAlongAllFourDiagonals() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("7k/8/8/8/8/8/8/K1B5 w - - 0 1"))
        val actual = engine.legalMovesFrom(2).map { it.to }.toSet()
        assertEquals("Unexpected bishop moves: $actual", setOf(9, 16, 11, 20, 29, 38, 47), actual)
    }

    @Test
    fun castlingStartsAvailableAndMovingKingsideRookOnlyRemovesKingsideRight() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("r3k2r/p7/8/8/8/8/8/R3K2R w KQkq - 0 1"))
        assertEquals(setOf(2, 6), engine.legalMovesFrom(4).map { it.to }.filter { it == 2 || it == 6 }.toSet())

        val rookMove = engine.legalMovesFrom(7).firstOrNull { it.to == 15 }
        assertNotNull(rookMove)
        engine.makeMove(rookMove!!)
        val blackPawnMove = engine.legalMovesFrom(48).firstOrNull { it.to == 40 }
        assertNotNull(blackPawnMove)
        engine.makeMove(blackPawnMove!!)

        val whiteKingMoves = engine.legalMovesFrom(4).map { it.to }.toSet()
        assertFalse(6 in whiteKingMoves)
        assertTrue(2 in whiteKingMoves)
    }

    @Test
    fun invalidFenDoesNotDestroyCurrentPosition() {
        val engine = ChessEngine()
        assertFalse(engine.loadFromFen("8/8/8/8/8/8/8/8 w - - 0 1"))
        assertEquals(32, engine.allPieces().size)
        assertEquals(PieceType.KING, engine.pieceAt(4)?.type)
    }

    @Test
    fun fenRejectsCastlingRightsWithoutOriginalRook() {
        val engine = ChessEngine()
        assertFalse(engine.loadFromFen("4k3/8/8/8/8/8/8/4K3 w K - 0 1"))
        assertEquals(32, ChessEngine().allPieces().size)
    }

    @Test
    fun fenRejectsEnPassantWithoutTheJustAdvancedPawn() {
        val engine = ChessEngine()
        assertFalse(engine.loadFromFen("4k3/8/8/8/8/8/8/4K3 w - d6 0 1"))
    }

    @Test
    fun aMoveCannotCaptureTheEnemyKing() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("k7/8/8/8/8/8/8/R3K3 w - - 0 1"))
        assertFalse(engine.legalMovesFrom(0).any { it.to == 56 })
    }

    @Test
    fun enPassantRemovesTheCapturedPawn() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1"))
        val move = engine.legalMovesFrom(36).firstOrNull { it.to == 43 && it.isEnPassant }
        assertNotNull(move)
        engine.makeMove(move!!)
        assertEquals(null, engine.pieceAt(35))
        assertEquals(Color.WHITE, engine.pieceAt(43)?.color)
    }

    @Test
    fun bareKingsAreInsufficientMaterial() {
        val engine = ChessEngine()
        assertTrue(engine.loadFromFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1"))
        assertEquals(GameStatus.DRAW_INSUFFICIENT, engine.status())
    } 
    @Test fun puzzleRookCornerIsValid() = validatePuzzle("m1_rook_corner")
    @Test fun puzzleRookCentralIsValid() = validatePuzzle("m1_rook_central")
    @Test fun puzzleRookAFileIsValid() = validatePuzzle("m1_rook_a_file")
    @Test fun puzzleRookHFileIsValid() = validatePuzzle("m1_rook_h_file")
    @Test fun puzzleRookRankFileIsValid() = validatePuzzle("m1_rook_rank_file")
    @Test fun puzzleSmotheredIsValid() = validatePuzzle("m1_smothered")

    private fun validatePuzzle(id: String) {
        val puzzle = PuzzleLibrary.byId(id) ?: throw AssertionError("$id: puzzle not found")
        val engine = ChessEngine()
        if (!engine.loadFromFen(puzzle.fen)) throw AssertionError("$id: invalid FEN")
        val firstUci = puzzle.solutionUci.firstOrNull() ?: throw AssertionError("$id: no solution")
        val move = engine.legalMoves().firstOrNull { it.uci() == firstUci }
            ?: throw AssertionError("$id: illegal first move $firstUci")
        val line = PuzzleValidator.verifyMove(engine, move, puzzle.mateIn)
            ?: throw AssertionError("$id: $firstUci does not force mate in ${puzzle.mateIn}")
        if (line.firstOrNull() != firstUci) throw AssertionError("$id: validator returned unexpected line $line")
    }
}
