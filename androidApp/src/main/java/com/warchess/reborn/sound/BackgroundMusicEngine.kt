package com.warchess.reborn.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight, original ambient fantasy score synthesized locally.
 * No downloaded tracks or network access are required.
 */
class BackgroundMusicEngine(context: Context) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var track: AudioTrack? = null
    @Volatile private var released = false
    @Volatile private var requested = false
    @Volatile private var volume = 0.22f

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        track?.setVolume(volume)
    }

    fun start() {
        if (released) return
        requested = true
        executor.execute {
            if (released || !requested || track != null) {
                track?.let { if (requested && !released && it.playState != AudioTrack.PLAYSTATE_PLAYING) it.play() }
                return@execute
            }
            try {
                val sampleRate = 22_050
                val seconds = 8
                val frames = sampleRate * seconds
                val pcm = synthesizeLoop(sampleRate, frames)
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                audioTrack.write(pcm, 0, pcm.size)
                audioTrack.setLoopPoints(0, frames, -1)
                audioTrack.setVolume(volume)
                track = audioTrack
                if (requested && !released) audioTrack.play()
            } catch (_: Throwable) {
                track?.release()
                track = null
            }
        }
    }

    fun stop() {
        requested = false
        executor.execute {
            track?.let {
                try {
                    if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.pause()
                    it.flush()
                } catch (_: Throwable) { }
            }
        }
    }

    private fun synthesizeLoop(sampleRate: Int, frames: Int): ByteArray {
        val chords = arrayOf(
            doubleArrayOf(146.83, 174.61, 220.00), // D minor
            doubleArrayOf(116.54, 146.83, 174.61), // B-flat
            doubleArrayOf(130.81, 164.81, 196.00), // F
            doubleArrayOf(130.81, 164.81, 196.00)  // C colour / suspended cadence
        )
        val bytes = ByteArray(frames * 4)
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            val chordIndex = ((t / 2.0).toInt()).coerceIn(0, 3)
            val chord = chords[chordIndex]
            val local = (t % 2.0) / 2.0
            val fadeIn = (local / 0.12).coerceIn(0.0, 1.0)
            val fadeOut = ((1.0 - local) / 0.12).coerceIn(0.0, 1.0)
            val envelope = (0.25 + 0.75 * kotlin.math.min(fadeIn, fadeOut))
            val pad = chord.sumOf { f ->
                sin(2.0 * PI * f * t) * 0.105 +
                    sin(2.0 * PI * f * 2.003 * t) * 0.025
            }
            val bass = sin(2.0 * PI * (chord[0] / 2.0) * t) * 0.12
            val pulseIndex = (t * 1.5).toInt() % 3
            val pulseFreq = chord[pulseIndex] * 2.0
            val pulsePhase = (t * 1.5) % 1.0
            val pulseEnvelope = kotlin.math.exp(-pulsePhase * 5.0) * 0.12
            val shimmer = sin(2.0 * PI * pulseFreq * t) * pulseEnvelope
            val value = ((pad + bass + shimmer) * envelope).coerceIn(-0.75, 0.75)
            val sample = (value * Short.MAX_VALUE).toInt().toShort().toInt()
            val offset = i * 4
            bytes[offset] = sample.toByte()
            bytes[offset + 1] = (sample shr 8).toByte()
            bytes[offset + 2] = sample.toByte()
            bytes[offset + 3] = (sample shr 8).toByte()
        }
        return bytes
    }

    fun release() {
        if (released) return
        released = true
        requested = false
        executor.shutdownNow()
        track?.let {
            try { it.stop() } catch (_: Throwable) { }
            it.release()
        }
        track = null
    }
}
