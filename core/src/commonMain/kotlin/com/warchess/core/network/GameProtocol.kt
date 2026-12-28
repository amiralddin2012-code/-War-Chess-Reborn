package com.warchess.core.network

import com.warchess.reborn.network.NetMessage
import com.warchess.reborn.network.NetworkProtocol

/** Stable shared facade for the versioned wire protocol. */
object GameProtocol {
    const val VERSION = NetworkProtocol.VERSION
    fun encode(message: NetMessage): String = NetworkProtocol.encode(message)
    fun decode(frame: String): NetMessage? = NetworkProtocol.decode(frame)
}
