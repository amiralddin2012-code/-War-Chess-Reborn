package com.warchess.reborn.network

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/** Host side of LAN multiplayer. One client is accepted for each game. */
class LanServer(
    private val port: Int = NetworkProtocol.DEFAULT_PORT,
    private val scope: CoroutineScope
) {
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private var acceptJob: Job? = null
    @Volatile private var stopping = false

    private val _events = MutableSharedFlow<String>(replay = 16, extraBufferCapacity = 32)
    val events: SharedFlow<String> = _events

    private val _connected = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    val connected: SharedFlow<Unit> = _connected

    private val _closed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closed: SharedFlow<Unit> = _closed

    fun start() {
        stopping = false
        acceptJob = scope.launch(Dispatchers.IO) {
            try {
                val listener = ServerSocket()
                listener.reuseAddress = true
                listener.bind(InetSocketAddress(port))
                serverSocket = listener
                Log.i(TAG, "Server listening on $port")

                val sock = listener.accept()
                if (stopping) {
                    sock.close()
                    return@launch
                }
                clientSocket = sock
                reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                _connected.tryEmit(Unit)
                readLoop()
            } catch (e: Exception) {
                if (!stopping) Log.e(TAG, "server", e)
            } finally {
                closeSockets()
                if (!stopping) _closed.tryEmit(Unit)
            }
        }
    }

    private suspend fun readLoop() {
        val input = reader ?: return
        while (!stopping) {
            val line = input.readLine() ?: break
            if (line.length > 4096) continue
            _events.tryEmit(line)
        }
    }

    fun send(line: String) {
        if (line.length > 4096 || stopping) return
        scope.launch(Dispatchers.IO) {
            try {
                writer?.apply { write(line); newLine(); flush() }
            } catch (e: Exception) {
                if (!stopping) Log.e(TAG, "send", e)
            }
        }
    }

    fun stop() {
        stopping = true
        acceptJob?.cancel()
        closeSockets()
        _closed.tryEmit(Unit)
    }

    private fun closeSockets() {
        try { reader?.close() } catch (_: Exception) {}
        try { writer?.close() } catch (_: Exception) {}
        try { clientSocket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        reader = null
        writer = null
        clientSocket = null
        serverSocket = null
    }

    companion object { private const val TAG = "LanServer" }
}
