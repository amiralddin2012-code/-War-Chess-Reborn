package com.warchess.reborn.sound

import android.content.Context

/** Backwards-compatible game-event facade over the procedural audio engine. */
class SoundManager(context: Context) {
    private val engine = WarChessAudioEngine(context)

    fun move() = engine.playStoneImpact()
    fun capture() = engine.playSwordClash(1.0f)
    fun check() = engine.playMagic(dreamy = true)
    fun win() = engine.playMagic(dreamy = true)
    fun lose() = engine.playMagic(dreamy = false)
    fun select() = engine.playArrowFly()
    fun puzzleSolved() = engine.playMagic(dreamy = true)
    fun blackStorm() = engine.playBlackStorm()
    fun fireBurst(pan: Float = 0f) = engine.playFireBurst(pan)
    fun iceShatter(pan: Float = 0f) = engine.playIceShatter(pan)
    fun holyChime(pan: Float = 0f) = engine.playHolyChime(pan)
    fun shadowPulse(pan: Float = 0f) = engine.playShadowPulse(pan)
    fun arrowFly(pan: Float = 0f) = engine.playArrowFly(pan)
    fun playSample(source: String, volume: Float = 1f, x: Float = 0f, distance: Float = 1f, z: Float = 0f) =
        engine.playSample(source, volume, x, distance, z)
    fun setVolume(volume: Float) = engine.setMasterVolume(volume)
    fun release() = engine.release()
}
