package com.warchess.reborn.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warchess.reborn.ai.AIConfig
import com.warchess.reborn.ai.AIPersonality
import com.warchess.reborn.ai.ChessAI
import com.warchess.reborn.engine.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class BattleEventType { MOVE, CAPTURE, CHECK, CHECKMATE, PROMOTION }

data class BattleEvent(
    val sequence: Long,
    val type: BattleEventType,
    val from: Int,
    val to: Int,
    val status: GameStatus
)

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
    val autoBattle: Boolean = false,
    val aiPersonality: AIPersonality = AIPersonality.TACTICAL,
    val aiDepth: Int = 2,
    val moveHistory: List<String> = emptyList(),
    val promotionPending: Pair<Int, Int>? = null,
    val battleEvent: BattleEvent? = null
)

class GameViewModel : ViewModel() {

    var engine = ChessEngine()
        private set
    private var ai = ChessAI(engine)
    private var aiJob: Job? = null
    private var gameGeneration = 0L
    private var battleEventSequence = 0L

    var state by mutableStateOf(GameUiState())
        private set

    var sound: ((String) -> Unit)? = null

    fun newGame(
        vsAI: Boolean,
        personality: AIPersonality,
        depth: Int,
        playerColor: Color,
        autoBattle: Boolean = false
    ) {
        cancelAiSearch()
        engine = ChessEngine()
        ai = ChessAI(engine)
        state = GameUiState(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            vsAI = vsAI,
            autoBattle = autoBattle,
            aiPersonality = personality,
            aiDepth = depth.coerceIn(1, 5),
            playerColor = playerColor
        )
        if (autoBattle || (vsAI && playerColor == Color.BLACK)) aiTurn()
    }

    fun loadPosition(fen: String, vsAI: Boolean, playerColor: Color) {
        cancelAiSearch()
        val nextEngine = ChessEngine()
        if (!nextEngine.loadFromFen(fen)) {
            nextEngine.reset()
        }
        engine = nextEngine
        ai = ChessAI(engine)
        state = GameUiState(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            vsAI = vsAI,
            playerColor = playerColor,
            aiDepth = 2,
            status = engine.status()
        )
        if (vsAI && engine.turn != playerColor && state.status !in terminalStatuses) aiTurn()
    }

    fun tapSquare(sq: Int) {
        if (sq !in 0..63 || state.isThinking || state.status in terminalStatuses) return
        if (state.autoBattle || (state.vsAI && state.turn != state.playerColor)) return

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
                } else {
                    state = state.copy(selected = null, highlights = emptySet())
                }
            }
        }
    }

    fun choosePromotion(type: PieceType) {
        val (from, to) = state.promotionPending ?: return
        val move = engine.legalMovesFrom(from).firstOrNull { it.to == to && it.promotion == type }
            ?: return
        state = state.copy(promotionPending = null)
        applyMove(move)
    }

    private fun applyMove(move: Move) {
        if (!engine.playMove(move)) return
        val nextStatus = engine.status()
        val wasCapture = move.captured != null
        val battleEvent = createBattleEvent(nextStatus, wasCapture, move)
        state = state.copy(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            selected = null,
            highlights = emptySet(),
            lastMove = move.from to move.to,
            status = nextStatus,
            promotionPending = null,
            moveHistory = state.moveHistory + move.uci(),
            battleEvent = battleEvent
        )
        playMoveSound(nextStatus, wasCapture, move)
        if ((state.autoBattle || (state.vsAI && engine.turn != state.playerColor)) && nextStatus !in terminalStatuses) {
            aiTurn()
        }
    }

    private fun aiTurn() {
        if (state.status in terminalStatuses || state.isThinking) return
        val searchedEngine = engine
        val searchedAi = ai
        val generation = gameGeneration
        val config = AIConfig(state.aiDepth, state.aiPersonality)
        state = state.copy(isThinking = true)

        aiJob = viewModelScope.launch {
            val move = withContext(Dispatchers.Default) {
                searchedAi.findBestMove(config)
            }
            if (generation != gameGeneration || searchedEngine !== engine) return@launch

            if (move == null) {
                val nextStatus = searchedEngine.status()
                state = state.copy(status = nextStatus, isThinking = false)
                return@launch
            }

            if (!searchedEngine.playMove(move)) {
                state = state.copy(isThinking = false)
                return@launch
            }
            val nextStatus = searchedEngine.status()
            val battleEvent = createBattleEvent(nextStatus, move.captured != null, move)
            state = state.copy(
                board = (0..63).map { searchedEngine.pieceAt(it) },
                turn = searchedEngine.turn,
                lastMove = move.from to move.to,
                status = nextStatus,
                isThinking = false,
                moveHistory = state.moveHistory + move.uci(),
                battleEvent = battleEvent
            )
            playMoveSound(nextStatus, move.captured != null, move)
            if (state.autoBattle && nextStatus !in terminalStatuses) {
                delay(700)
                if (generation == gameGeneration && searchedEngine === engine) aiTurn()
            }
        }
    }

    private fun createBattleEvent(status: GameStatus, wasCapture: Boolean, move: Move): BattleEvent {
        val type = when {
            status == GameStatus.CHECKMATE -> BattleEventType.CHECKMATE
            status == GameStatus.CHECK -> BattleEventType.CHECK
            move.promotion != null -> BattleEventType.PROMOTION
            wasCapture -> BattleEventType.CAPTURE
            else -> BattleEventType.MOVE
        }
        battleEventSequence += 1L
        return BattleEvent(battleEventSequence, type, move.from, move.to, status)
    }

    private fun playMoveSound(status: GameStatus, wasCapture: Boolean, move: Move) {
        when {
            status == GameStatus.CHECKMATE -> sound?.invoke(
                if (engine.turn == state.playerColor) "lose" else "win"
            )
            status == GameStatus.CHECK -> sound?.invoke("check")
            move.promotion != null -> sound?.invoke("promotion")
            wasCapture -> sound?.invoke("capture")
            else -> sound?.invoke("move")
        }
    }

    fun undo() {
        if (state.isThinking) return
        cancelAiSearch()
        if (!engine.undoLastMove()) return
        var undoneMoves = 1
        if (state.vsAI && engine.undoLastMove()) undoneMoves++
        state = state.copy(
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            selected = null,
            highlights = emptySet(),
            lastMove = null,
            promotionPending = null,
            status = engine.status(),
            moveHistory = state.moveHistory.dropLast(undoneMoves.coerceAtMost(state.moveHistory.size)),
            battleEvent = null
        )
    }

    private fun cancelAiSearch() {
        gameGeneration++
        aiJob?.cancel()
        aiJob = null
    }

    override fun onCleared() {
        cancelAiSearch()
        sound = null
        super.onCleared()
    }

    private companion object {
        val terminalStatuses = setOf(
            GameStatus.CHECKMATE,
            GameStatus.STALEMATE,
            GameStatus.DRAW_50MOVE,
            GameStatus.DRAW_INSUFFICIENT
        )
    }
}
