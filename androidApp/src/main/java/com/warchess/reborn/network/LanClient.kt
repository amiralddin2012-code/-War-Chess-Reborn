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
import java.net.Socket

/** Client side of LAN multiplayer. */
class LanClient(private val scope: CoroutineScope) {
    private var socket: Socket? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private var connectJob: Job? = null
    @Volatile private var stopping = false

    private val _events = MutableSharedFlow<String>(replay = 16, extraBufferCapacity = 32)
    val events: SharedFlow<String> = _events

    private val _connected = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    val connected: SharedFlow<Unit> = _connected

    private val _error = MutableSharedFlow<String>(replay = 4, extraBufferCapacity = 4)
    val error: SharedFlow<String> = _error

    private val _closed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closed: SharedFlow<Unit> = _closed

    fun connect(host: String, port: Int) {
        stopping = false
        connectJob = scope.launch(Dispatchers.IO) {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(host, port), 5000)
                if (stopping) {
                    sock.close()
                    return@launch
                }
                socket = sock
                reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                _connected.tryEmit(Unit)
                readLoop()
            } catch (e: Exception) {
                if (!stopping) {
                    Log.e(TAG, "connect/read", e)
                    _error.tryEmit("فشل الاتصال: ${e.message}")
                }
            } finally {
                closeSocket()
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
                if (!stopping) {
                    Log.e(TAG, "send", e)
                    _error.tryEmit("انقطع الإرسال: ${e.message}")
                }
            }
        }
    }

    fun stop() {
        stopping = true
        connectJob?.cancel()
        closeSocket()
        _closed.tryEmit(Unit)
    }

    private fun closeSocket() {
        try { reader?.close() } catch (_: Exception) {}
        try { writer?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        reader = null
        writer = null
        socket = null
    }

    companion object { private const val TAG = "LanClient" }
}
