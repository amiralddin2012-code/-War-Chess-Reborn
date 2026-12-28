package com.warchess.reborn.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.warchess.reborn.engine.ChessEngine
import com.warchess.reborn.engine.Color
import com.warchess.reborn.engine.GameStatus
import com.warchess.reborn.engine.Piece
import com.warchess.reborn.puzzles.Puzzle
import com.warchess.reborn.puzzles.PuzzleLibrary
import com.warchess.reborn.puzzles.PuzzleValidator

data class PuzzleUiState(
    val puzzle: Puzzle? = null,
    val board: List<Piece?> = List(64) { null },
    val turn: Color = Color.WHITE,
    val selected: Int? = null,
    val highlights: Set<Int> = emptySet(),
    val solverColor: Color = Color.WHITE,
    val solved: Boolean = false,
    val message: String = "",
    val solutionShown: Boolean = false,
    val solutionMoves: List<String> = emptyList()
)

class PuzzleViewModel : ViewModel() {

    var engine = ChessEngine()
    var state by mutableStateOf(PuzzleUiState())
        private set
    var sound: ((String) -> Unit)? = null

    fun load(puzzle: Puzzle) {
        engine = ChessEngine()
        engine.loadFromFen(puzzle.fen)
        state = PuzzleUiState(
            puzzle = puzzle,
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            solverColor = engine.turn,
            message = "${puzzle.title} — كش مات في ${puzzle.mateIn} نقلة"
        )
    }

    fun tapSquare(sq: Int) {
        val p = state.puzzle ?: return
        if (state.solved || state.solutionShown) return
        if (engine.turn != state.solverColor) return

        val sel = state.selected
        if (sel == null) {
            val piece = engine.pieceAt(sq)
            if (piece != null && piece.color == state.solverColor) {
                val moves = engine.legalMovesFrom(sq).map { it.to }.toSet()
                state = state.copy(selected = sq, highlights = moves)
                sound?.invoke("select")
            }
        } else {
            if (sq == sel) {
                state = state.copy(selected = null, highlights = emptySet())
                return
            }
            val moves = engine.legalMovesFrom(sel).filter { it.to == sq }
            if (moves.isEmpty()) {
                val piece = engine.pieceAt(sq)
                if (piece != null && piece.color == state.solverColor) {
                    state = state.copy(
                        selected = sq,
                        highlights = engine.legalMovesFrom(sq).map { it.to }.toSet()
                    )
                } else state = state.copy(selected = null, highlights = emptySet())
                return
            }
            val move = moves.first()
            // Verify: does this move force mate in N (≤ puzzle.mateIn)?
            val solution = PuzzleValidator.verifyMove(engine, move, p.mateIn)
            if (solution != null) {
                // Correct!
                if (!engine.playMove(move)) return
                state = state.copy(
                    board = (0..63).map { engine.pieceAt(it) },
                    turn = engine.turn,
                    selected = null,
                    highlights = emptySet(),
                    solved = true,
                    message = "✅ صحيح! كش مات في ${p.mateIn}",
                    solutionMoves = solution
                )
                sound?.invoke("puzzleSolved")
            } else {
                // Wrong: try anyway to give feedback
                state = state.copy(
                    selected = null,
                    highlights = emptySet(),
                    message = "❌ ليست الحل الصحيح. حاول مرة أخرى."
                )
                sound?.invoke("check")
            }
        }
    }

    fun showSolution() {
        val p = state.puzzle ?: return
        val sol = PuzzleValidator.findMateInN(engine, p.mateIn)
        state = state.copy(
            solutionShown = true,
            solutionMoves = sol ?: emptyList(),
            message = if (sol != null) "الحل: ${sol.joinToString(" → ")}" else "لم يتم إيجاد حل"
        )
    }

    fun reset() {
        val p = state.puzzle ?: return
        load(p)
    }

    fun nextPuzzle() {
        val current = state.puzzle ?: return
        val idx = PuzzleLibrary.all.indexOfFirst { it.id == current.id }
        val next = PuzzleLibrary.all.getOrNull(idx + 1) ?: PuzzleLibrary.all.firstOrNull() ?: return
        load(next)
    }
}
