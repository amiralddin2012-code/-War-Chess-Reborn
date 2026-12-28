package com.warchess.reborn.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warchess.reborn.engine.*
import com.warchess.reborn.network.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed class NetworkRole { object Host: NetworkRole(); object Client: NetworkRole() }

data class NetworkUiState(
    val role: NetworkRole? = null,
    val connected: Boolean = false,
    val discovering: Boolean = false,
    val services: List<LanDiscovery.DiscoveredService> = emptyList(),
    val myColor: Color = Color.WHITE,
    val board: List<Piece?> = List(64) { null },
    val turn: Color = Color.WHITE,
    val selected: Int? = null,
    val highlights: Set<Int> = emptySet(),
    val lastMove: Pair<Int, Int>? = null,
    val status: GameStatus = GameStatus.ONGOING,
    val error: String = "",
    val info: String = ""
)

class NetworkViewModel : ViewModel() {

    private var engine = ChessEngine()
    var state by mutableStateOf(NetworkUiState())
        private set

    private var discovery: LanDiscovery? = null
    private var server: LanServer? = null
    private var client: LanClient? = null
    private var discoveryCollectorStarted = false

    fun initDiscovery(context: Context) {
        if (discovery == null) discovery = LanDiscovery(context)
        if (!discoveryCollectorStarted) {
            discoveryCollectorStarted = true
            viewModelScope.launch {
                discovery?.services?.collectLatest { list ->
                    state = state.copy(services = list)
                }
            }
        }
    }

    fun hostGame(context: Context, playerName: String) {
        stopAll()
        val d = discovery ?: LanDiscovery(context).also { discovery = it }
        engine = ChessEngine()
        val srv = LanServer(scope = viewModelScope)
        server = srv
        state = NetworkUiState(
            role = NetworkRole.Host,
            services = d.services.value,
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            info = "جاري بدء الاستضافة..."
        )
        d.register(playerName, NetworkProtocol.DEFAULT_PORT)
        srv.start()
        viewModelScope.launch {
            srv.connected.collectLatest {
                // Host plays White
                state = state.copy(connected = true, myColor = Color.WHITE,
                    board = (0..63).map { engine.pieceAt(it) }, turn = engine.turn,
                    info = "متصل — أنت الأبيض")
                srv.send(NetworkProtocol.encode(NetworkProtocol.hello("WHITE")))
            }
        }
        viewModelScope.launch {
            srv.events.collectLatest { line -> handleIncoming(line) }
        }
        viewModelScope.launch {
            srv.closed.collectLatest {
                if (server === srv) state = state.copy(connected = false, info = "انقطع اتصال اللاعب")
            }
        }
    }

    fun joinGame(service: LanDiscovery.DiscoveredService) {
        stopAll()
        engine = ChessEngine()
        val cli = LanClient(scope = viewModelScope)
        client = cli
        state = NetworkUiState(
            role = NetworkRole.Client,
            services = discovery?.services?.value.orEmpty(),
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn,
            info = "جاري الاتصال بـ ${service.name}..."
        )
        viewModelScope.launch {
            cli.connected.collectLatest {
                state = state.copy(connected = true, myColor = Color.BLACK,
                    board = (0..63).map { engine.pieceAt(it) }, turn = engine.turn,
                    info = "متصل — أنت الأسود")
                cli.send(NetworkProtocol.encode(NetworkProtocol.hello("BLACK")))
            }
        }
        viewModelScope.launch {
            cli.events.collectLatest { line -> handleIncoming(line) }
        }
        viewModelScope.launch {
            cli.error.collectLatest { err -> state = state.copy(error = err) }
        }
        viewModelScope.launch {
            cli.closed.collectLatest {
                if (client === cli) state = state.copy(connected = false, info = "انقطع الاتصال")
            }
        }
        cli.connect(service.host, service.port)
    }

    fun startDiscovery() {
        discovery?.discover()
        state = state.copy(discovering = true)
    }

    fun stopDiscovery() {
        discovery?.stopDiscovery()
        state = state.copy(discovering = false)
    }

    private fun handleIncoming(line: String) {
        val msg = NetworkProtocol.decode(line) ?: return
        when (msg.type) {
            "HELLO" -> {
                val myColor = when (msg.payload) {
                    "WHITE" -> Color.BLACK
                    "BLACK" -> Color.WHITE
                    else -> return
                }
                state = state.copy(myColor = myColor)
            }
            "START" -> {
                state = state.copy(info = "بدأت المباراة")
            }
            "MOVE" -> {
                if (!state.connected || engine.turn == state.myColor) return
                val move = Move.parseUci(msg.payload, engine)
                if (move != null) {
                    if (!engine.playMove(move)) return
                    state = state.copy(
                        board = (0..63).map { engine.pieceAt(it) },
                        turn = engine.turn,
                        lastMove = move.from to move.to,
                        status = engine.status()
                    )
                }
            }
            "RESIGN" -> {
                state = state.copy(status = GameStatus.CHECKMATE, info = "الخصم استسلم! فزت.")
            }
            "DISCONNECT" -> {
                stopAll()
                state = state.copy(info = "انقطع الاتصال")
            }
        }
    }

    fun tapSquare(sq: Int) {
        if (!state.connected) return
        if (engine.turn != state.myColor) return
        if (state.status in setOf(GameStatus.CHECKMATE, GameStatus.STALEMATE,
                GameStatus.DRAW_50MOVE, GameStatus.DRAW_INSUFFICIENT)) return

        val sel = state.selected
        if (sel == null) {
            val p = engine.pieceAt(sq)
            if (p != null && p.color == engine.turn) {
                state = state.copy(selected = sq,
                    highlights = engine.legalMovesFrom(sq).map { it.to }.toSet())
            }
        } else {
            if (sq == sel) { state = state.copy(selected = null, highlights = emptySet()); return }
            val moves = engine.legalMovesFrom(sel).filter { it.to == sq }
            if (moves.isNotEmpty()) {
                val move = moves.first()
                if (!engine.playMove(move)) return
                val st = engine.status()
                state = state.copy(
                    board = (0..63).map { engine.pieceAt(it) },
                    turn = engine.turn, selected = null, highlights = emptySet(),
                    lastMove = move.from to move.to, status = st
                )
                val line = NetworkProtocol.encode(NetworkProtocol.move(move.uci()))
                server?.send(line)
                client?.send(line)
            } else {
                val p = engine.pieceAt(sq)
                if (p != null && p.color == engine.turn) {
                    state = state.copy(selected = sq,
                        highlights = engine.legalMovesFrom(sq).map { it.to }.toSet())
                } else state = state.copy(selected = null, highlights = emptySet())
            }
        }
    }

    fun resign() {
        val line = NetworkProtocol.encode(NetworkProtocol.resign())
        server?.send(line); client?.send(line)
        state = state.copy(status = GameStatus.CHECKMATE, info = "استسلمت")
    }

    fun stopAll() {
        discovery?.unregister()
        discovery?.stopDiscovery()
        val oldServer = server
        val oldClient = client
        server = null
        client = null
        oldServer?.stop()
        oldClient?.stop()
        engine = ChessEngine()
        state = NetworkUiState(
            services = discovery?.services?.value.orEmpty(),
            board = (0..63).map { engine.pieceAt(it) },
            turn = engine.turn
        )
    }

    override fun onCleared() { stopAll(); super.onCleared() }
}
