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
import java.net.ServerSocket
import java.net.Socket

/**
 * Host side of LAN multiplayer.
 * Listens on TCP for a client connection, exchanges line-delimited JSON.
 */
class LanServer(
    private val port: Int = NetworkProtocol.DEFAULT_PORT,
    private val scope: CoroutineScope
) {

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private var acceptJob: Job? = null
    private var readJob: Job? = null

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val events: SharedFlow<String> = _events

    private val _connected = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val connected: SharedFlow<Unit> = _connected

    fun start() {
        acceptJob = scope.launch(Dispatchers.IO) {
            try {
                serverSocket = ServerSocket(port).apply { reuseAddress = true }
                Log.i(TAG, "Server listening on $port")
                val sock = serverSocket!!.accept()
                clientSocket = sock
                reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                _connected.tryEmit(Unit)
                readLoop()
            } catch (e: Exception) { Log.e(TAG, "accept", e) }
        }
    }

    private suspend fun readLoop() {
        val r = reader ?: return
        try {
            while (true) {
                val line = r.readLine() ?: break
                _events.tryEmit(line)
            }
        } catch (e: Exception) { Log.e(TAG, "read", e) }
    }

    fun send(line: String) {
        scope.launch(Dispatchers.IO) {
            try {
                writer?.apply { write(line); newLine(); flush() }
            } catch (e: Exception) { Log.e(TAG, "send", e) }
        }
    }

    fun stop() {
        acceptJob?.cancel(); readJob?.cancel()
        try { reader?.close() } catch (_: Exception) {}
        try { writer?.close() } catch (_: Exception) {}
        try { clientSocket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null; clientSocket = null; reader = null; writer = null
    }

    companion object { private const val TAG = "LanServer" }
}
