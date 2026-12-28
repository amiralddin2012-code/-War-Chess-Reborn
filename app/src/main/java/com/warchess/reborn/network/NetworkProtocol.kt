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
    private val supportedTypes = setOf(
        "HELLO", "START", "MOVE", "RESIGN", "CHAT", "DISCONNECT", "PING", "PONG"
    )

    fun encode(msg: NetMessage): String = json.encodeToString(msg.copy(version = VERSION))

    fun decode(line: String): NetMessage? {
        if (line.isBlank() || line.length > 4096) return null
        return try {
            json.decodeFromString<NetMessage>(line).takeIf {
                it.version == VERSION && it.type in supportedTypes && it.payload.length <= 2048
            }
        } catch (_: Exception) {
            null
        }
    }

    fun hello(color: String) = NetMessage("HELLO", color)
    fun start(yourColor: String) = NetMessage("START", yourColor)
    fun move(uci: String) = NetMessage("MOVE", uci)
    fun resign() = NetMessage("RESIGN")
    fun chat(text: String) = NetMessage("CHAT", text.take(2048))
    fun disconnect() = NetMessage("DISCONNECT")
    fun ping() = NetMessage("PING")
    fun pong() = NetMessage("PONG")
}
