package com.warchess.reborn.game

import com.warchess.reborn.ai.AIPersonality
import com.warchess.reborn.engine.Color
import com.warchess.reborn.engine.PieceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameViewModelTest {

    private fun localGame(): GameViewModel = GameViewModel().apply {
        newGame(
            vsAI = false,
            personality = AIPersonality.TACTICAL,
            depth = 2,
            playerColor = Color.WHITE
        )
    }

    @Test
    fun newGameStartsWithAPlayableStandardChessPosition() {
        val vm = localGame()

        assertEquals(32, vm.state.board.count { it != null })
        assertEquals(Color.WHITE, vm.state.turn)
        assertEquals(20, vm.engine.legalMoves().size)
        assertEquals(PieceType.PAWN, vm.state.board[8]?.type)
        assertEquals(PieceType.KING, vm.state.board[4]?.type)
        assertEquals(PieceType.KING, vm.state.board[60]?.type)
    }

    @Test
    fun selectingPawnPublishesLegalDestinationSquares() {
        val vm = localGame()

        vm.tapSquare(8)

        assertEquals(8, vm.state.selected)
        assertTrue(vm.state.highlights.contains(16))
        assertTrue(vm.state.highlights.contains(24))
        assertFalse(vm.state.highlights.contains(25))
    }

    @Test
    fun legalMoveUpdatesThePublishedBoardState() {
        val vm = localGame()

        vm.tapSquare(8)
        vm.tapSquare(16)

        assertNull(vm.state.board[8])
        assertNotNull(vm.state.board[16])
        assertEquals(PieceType.PAWN, vm.state.board[16]?.type)
        assertEquals(Color.BLACK, vm.state.turn)
        assertNull(vm.state.selected)
        assertTrue(vm.state.highlights.isEmpty())
    }

    @Test
    fun legalMovePublishesSequencedBattleEvent() {
        val vm = localGame()

        vm.tapSquare(8)
        vm.tapSquare(16)

        assertEquals(BattleEventType.MOVE, vm.state.battleEvent?.type)
        assertEquals(8, vm.state.battleEvent?.from)
        assertEquals(16, vm.state.battleEvent?.to)
        assertEquals(1L, vm.state.battleEvent?.sequence)
    }

    @Test
    fun capturePublishesCaptureBattleEvent() {
        val vm = GameViewModel()
        vm.loadPosition(
            fen = "4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1",
            vsAI = false,
            playerColor = Color.WHITE
        )

        vm.tapSquare(28)
        vm.tapSquare(35)

        assertEquals(BattleEventType.CAPTURE, vm.state.battleEvent?.type)
        assertEquals(28, vm.state.battleEvent?.from)
        assertEquals(35, vm.state.battleEvent?.to)
    }

    @Test
    fun illegalMoveDoesNotChangeTheEngineBoard() {
        val vm = localGame()

        vm.tapSquare(8)
        vm.tapSquare(25)

        assertNotNull(vm.state.board[8])
        assertNull(vm.state.board[25])
        assertEquals(Color.WHITE, vm.state.turn)
        assertNull(vm.state.selected)
    }

    @Test
    fun captureAndUndoRestoreBothPieces() {
        val vm = GameViewModel()
        vm.loadPosition(
            fen = "4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1",
            vsAI = false,
            playerColor = Color.WHITE
        )

        vm.tapSquare(28)
        vm.tapSquare(35)

        assertNull(vm.state.board[28])
        assertEquals(Color.WHITE, vm.state.board[35]?.color)

        vm.undo()

        assertEquals(Color.WHITE, vm.state.board[28]?.color)
        assertEquals(PieceType.PAWN, vm.state.board[35]?.type)
        assertEquals(Color.BLACK, vm.state.board[35]?.color)
        assertTrue(vm.state.moveHistory.isEmpty())
    }

    @Test
    fun undoRemovesTheCorrespondingMoveFromHistory() {
        val vm = localGame()

        vm.tapSquare(8)
        vm.tapSquare(16)
        assertEquals(1, vm.state.moveHistory.size)

        vm.undo()

        assertEquals(32, vm.state.board.count { it != null })
        assertTrue(vm.state.moveHistory.isEmpty())
        assertEquals(Color.WHITE, vm.state.turn)
    }

    @Test
    fun promotionChoiceChangesPawnIntoSelectedPiece() {
        val vm = GameViewModel()
        vm.loadPosition(
            fen = "7k/4P3/8/8/8/8/8/4K3 w - - 0 1",
            vsAI = false,
            playerColor = Color.WHITE
        )

        vm.tapSquare(52)
        vm.tapSquare(60)
        assertEquals(52 to 60, vm.state.promotionPending)

        vm.choosePromotion(PieceType.QUEEN)

        assertEquals(PieceType.QUEEN, vm.state.board[60]?.type)
        assertEquals(Color.WHITE, vm.state.board[60]?.color)
        assertNull(vm.state.board[52])
    }
}
