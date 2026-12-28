package com.warchess.core.network

/** Transport contract shared by Android LAN and future iOS transports. */
interface MultiplayerClient {
    val isConnected: Boolean
    suspend fun connect(host: String, port: Int)
    suspend fun send(frame: String)
    suspend fun receive(): String?
    suspend fun disconnect()
}
