package com.warchess.reborn.sound

import android.media.AudioManager
import android.media.ToneGenerator

class SoundManager {
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 60)

    fun move() = tone.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
    fun capture() = tone.startTone(ToneGenerator.TONE_PROP_ACK, 100)
    fun check() = tone.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 180)
    fun win() = tone.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 300)
    fun lose() = tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
    fun select() = tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 40)
    fun puzzleSolved() = tone.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 500)
    fun release() = tone.release()
}
