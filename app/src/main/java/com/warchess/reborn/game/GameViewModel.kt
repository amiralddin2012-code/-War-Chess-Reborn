package com.warchess.reborn.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.warchess.reborn.ai.AIConfig
import com.warchess.reborn.ai.AIPersonality
import com.warchess.reborn.ai.ChessAI
import com.warchess.reborn.engine.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class GameUiState(
    val board: List<Piece?> = List(64) { null },
    val turn: Color = Color.WHITE,
    val selected: Int? = null,
    val highlights: Set<Int> = emptySet(),
    val lastMove: Pair<Int, Int>? = null,
    val status: GameStatus = GameStatus.ONGOING,
    val isThinking: Boolean = false,
    val playerColor: Color = Color.WHITE,
    val vsAI: Boolean = true,
    val aiPersonality: AIPersonality = AIPersonality.TACTICAL,
    val aiDepth: Int = 2,
    val moveHistory: List<String> = emptyList(),
    val promotionPending: Pair<Int, Int>? = null
)

class GameViewModel : ViewModel() {

    var engine = ChessEngine()
    private var ai = ChessAI(engine)
    private val scope = CoroutineScope(Dispatchers.Default)

    var state by mutableStateOf(GameUiState())
        private set

    var sound: ((String) -> Unit)? = null

    fun newGame(
        vsAI: Boolean,
        personality: AIPersonality,
        depth: Int,
        playerColor: Color
    ) {
        engine = ChessEngine()
        ai = ChessAI(engine)
        state = GameUiState(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            vsAI = vsAI,
            aiPersonality = personality,
            aiDepth = depth,
            playerColor = playerColor
        )
        if (vsAI && playerColor == Color.BLACK) aiTurn()
    }

    fun loadPosition(fen: String, vsAI: Boolean, playerColor: Color) {
        engine = ChessEngine()
        engine.loadFromFen(fen)
        ai = ChessAI(engine)
        state = GameUiState(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            vsAI = vsAI,
            playerColor = playerColor,
            aiDepth = 2
        )
    }

    fun tapSquare(sq: Int) {
        if (state.isThinking) return
        if (state.vsAI && state.turn != state.playerColor) return
        if (state.status == GameStatus.CHECKMATE || state.status == GameStatus.STALEMATE) return

        val sel = state.selected
        if (sel == null) {
            val p = engine.pieceAt(sq)
            if (p != null && p.color == engine.turn) {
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
            if (moves.isNotEmpty()) {
                if (moves.size > 1 && moves.any { it.promotion != null }) {
                    state = state.copy(promotionPending = sel to sq)
                    return
                }
                applyMove(moves.first())
            } else {
                val p = engine.pieceAt(sq)
                if (p != null && p.color == engine.turn) {
                    state = state.copy(
                        selected = sq,
                        highlights = engine.legalMovesFrom(sq).map { it.to }.toSet()
                    )
                } else state = state.copy(selected = null, highlights = emptySet())
            }
        }
    }

    fun choosePromotion(type: PieceType) {
        val (from, to) = state.promotionPending ?: return
        val move = engine.legalMovesFrom(from).first { it.to == to && it.promotion == type }
        state = state.copy(promotionPending = null)
        applyMove(move)
    }

    private fun applyMove(move: Move) {
        engine.makeMove(move)
        val st = engine.status()
        val wasCapture = move.captured != null
        state = state.copy(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            selected = null,
            highlights = emptySet(),
            lastMove = move.from to move.to,
            status = st,
            moveHistory = state.moveHistory + move.uci()
        )
        when {
            st == GameStatus.CHECKMATE -> sound?.invoke(if (engine.turn == state.playerColor) "lose" else "win")
            st == GameStatus.CHECK -> sound?.invoke("check")
            wasCapture -> sound?.invoke("capture")
            else -> sound?.invoke("move")
        }
        if (state.vsAI && engine.turn != state.playerColor &&
            st != GameStatus.CHECKMATE && st != GameStatus.STALEMATE) aiTurn()
    }

    private fun aiTurn() {
        state = state.copy(isThinking = true)
        scope.launch {
            val cfg = AIConfig(state.aiDepth, state.aiPersonality)
            val move = ai.findBestMove(cfg)
            if (move != null) {
                engine.makeMove(move)
                val st = engine.status()
                state = state.copy(
                    board = (0..63).map { engine.pieceAt(it) },
                    turn = engine.turn,
                    lastMove = move.from to move.to,
                    status = st,
                    isThinking = false,
                    moveHistory = state.moveHistory + move.uci()
                )
                when {
                    st == GameStatus.CHECKMATE -> sound?.invoke(if (engine.turn == state.playerColor) "lose" else "win")
                    st == GameStatus.CHECK -> sound?.invoke("check")
                    move.captured != null -> sound?.invoke("capture")
                    else -> sound?.invoke("move")
                }
            } else state = state.copy(isThinking = false)
        }
    }

    fun undo() {
        if (state.isThinking) return
        if (engine.undoLastMove()) {
            if (state.vsAI) engine.undoLastMove()
            state = state.copy(
                board = (0..63).map { engine.pieceAt(it) },
                turn = engine.turn,
                selected = null,
                highlights = emptySet(),
                lastMove = null,
                status = engine.status()
            )
        }
    }
}
