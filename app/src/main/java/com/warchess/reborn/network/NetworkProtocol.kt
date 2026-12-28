package com.warchess.reborn.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class NetMessage(
    val type: String,
    val payload: String = "",
    val version: Int = 1
)

object NetworkProtocol {
    const val VERSION = 1
    const val SERVICE_TYPE = "_warchess._tcp."
    const val DEFAULT_PORT = 45678

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(msg: NetMessage): String = json.encodeToString(msg)
    fun decode(line: String): NetMessage? = try {
        json.decodeFromString<NetMessage>(line)
    } catch (e: Exception) { null }

    // Message factories
    fun hello(color: String) = NetMessage("HELLO", color)
    fun start(yourColor: String) = NetMessage("START", yourColor)
    fun move(uci: String) = NetMessage("MOVE", uci)
    fun resign() = NetMessage("RESIGN")
    fun chat(text: String) = NetMessage("CHAT", text)
    fun disconnect() = NetMessage("DISCONNECT")
    fun ping() = NetMessage("PING")
    fun pong() = NetMessage("PONG")
}
