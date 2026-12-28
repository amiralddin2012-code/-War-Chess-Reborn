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

/**
 * Client side of LAN multiplayer.
 * Connects to a discovered host and exchanges line-delimited JSON.
 */
class LanClient(private val scope: CoroutineScope) {

    private var socket: Socket? = null
    private var reader: BufferedReader? = null
    private var writer: BufferedWriter? = null
    private var connectJob: Job? = null

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val events: SharedFlow<String> = _events

    private val _connected = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val connected: SharedFlow<Unit> = _connected

    private val _error = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val error: SharedFlow<String> = _error

    fun connect(host: String, port: Int) {
        connectJob = scope.launch(Dispatchers.IO) {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(host, port), 5000)
                socket = sock
                reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                _connected.tryEmit(Unit)
                readLoop()
            } catch (e: Exception) {
                Log.e(TAG, "connect", e)
                _error.tryEmit("فشل الاتصال: ${e.message}")
            }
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
        connectJob?.cancel()
        try { reader?.close() } catch (_: Exception) {}
        try { writer?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        socket = null; reader = null; writer = null
    }

    companion object { private const val TAG = "LanClient" }
}
