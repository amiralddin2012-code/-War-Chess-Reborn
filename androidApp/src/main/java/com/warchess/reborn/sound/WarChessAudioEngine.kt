package com.warchess.reborn.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Native Android procedural audio engine for War Chess Reborn.
 *
 * Procedural effects are synthesized as PCM and played through AudioTrack.
 * External samples are streamed through MediaPlayer and can be positioned
 * across the stereo field with distance attenuation.
 */
class WarChessAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val sampleRate = 44_100
    // Bound synthesis concurrency and queued work. A burst of captures must not
    // create dozens of threads or allocate unbounded PCM buffers on older phones.
    private val executor = ThreadPoolExecutor(
        2,
        3,
        30L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(24),
        ThreadFactory { task ->
            Thread(task, "WarChess-Audio").apply { isDaemon = true }
        },
        ThreadPoolExecutor.DiscardOldestPolicy()
    )
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeTracks = ConcurrentHashMap.newKeySet<AudioTrack>()
    private val activePlayers = ConcurrentHashMap.newKeySet<MediaPlayer>()
    @Volatile private var masterVolume = 0.8f
    @Volatile private var released = false

    fun setMasterVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
    }

    fun playSwordClash(intensity: Float = 1f, pan: Float = 0f) {
        val duration = 0.18
        playPcm(duration, pan) { t ->
            val noise = Random.nextDouble(-1.0, 1.0)
            val metallic = sin(2.0 * PI * 1_850.0 * t) * 0.24 +
                sin(2.0 * PI * 2_730.0 * t) * 0.13
            (noise * exp(-t * 29.0) * 0.55 + metallic * exp(-t * 12.0)) *
                intensity.coerceIn(0f, 1.5f)
        }
    }

    fun playStoneImpact(pan: Float = 0f) {
        playPcm(0.42, pan) { t ->
            val phase = 2.0 * PI * (150.0 * t - 55.0 * t * t)
            val body = sin(phase) * exp(-t * 8.5)
            val grit = Random.nextDouble(-1.0, 1.0) * exp(-t * 32.0) * 0.16
            body * 0.85 + grit
        }
    }

    fun playArrowFly(pan: Float = 0f) {
        var low = 0.0
        playPcm(0.32, pan) { t ->
            val white = Random.nextDouble(-1.0, 1.0)
            low += (white - low) * 0.20
            val sweep = 0.18 + 0.82 * sin(PI * (t / 0.32)).coerceAtLeast(0.0)
            (white - low) * sweep * 0.62
        }
    }

    fun playMagic(dreamy: Boolean = true, pan: Float = 0f) {
        val duration = if (dreamy) 1.5 else 1.25
        playPcm(duration, pan) { t ->
            val start = if (dreamy) 440.0 else 110.0
            val end = if (dreamy) 880.0 else 55.0
            val frequency = start + (end - start) * (t / duration)
            val fundamental = sin(2.0 * PI * frequency * t)
            val overtone = if (dreamy) sin(2.0 * PI * frequency * 2.01 * t) * 0.22
                else sin(2.0 * PI * frequency * 1.48 * t) * 0.30
            val envelope = exp(-t * if (dreamy) 2.7 else 2.9)
            (fundamental + overtone) * envelope * if (dreamy) 0.28 else 0.42
        }
    }

    fun playFireBurst(pan: Float = 0f) {
        playPcm(0.72, pan) { t ->
            val crackle = Random.nextDouble(-1.0, 1.0) * exp(-t * 5.5)
            val roar = sin(2.0 * PI * (95.0 - 42.0 * t) * t) * exp(-t * 3.2)
            (crackle * 0.38 + roar * 0.62) * (1.0 - t / 0.72).coerceAtLeast(0.0)
        }
    }

    fun playIceShatter(pan: Float = 0f) {
        playPcm(0.58, pan) { t ->
            val shards = Random.nextDouble(-1.0, 1.0) * exp(-t * 12.0)
            val chime = sin(2.0 * PI * (1_450.0 + 1_800.0 * t) * t) * exp(-t * 5.0)
            shards * 0.42 + chime * 0.38
        }
    }

    fun playHolyChime(pan: Float = 0f) {
        playPcm(1.35, pan) { t ->
            val envelope = exp(-t * 2.4)
            val bell = sin(2.0 * PI * 659.25 * t) * 0.32 +
                sin(2.0 * PI * 987.77 * t) * 0.22 +
                sin(2.0 * PI * 1_318.51 * t) * 0.12
            bell * envelope
        }
    }

    /** Rising harmonic flourish for a pawn promotion. */
    fun playPromotion(pan: Float = 0f) {
        playPcm(1.05, pan) { t ->
            val progress = (t / 1.05).coerceIn(0.0, 1.0)
            val frequency = 330.0 + 990.0 * progress * progress
            val swell = sin(PI * progress).coerceAtLeast(0.0)
            val fundamental = sin(2.0 * PI * frequency * t)
            val fifth = sin(2.0 * PI * frequency * 1.5 * t) * 0.32
            val shimmer = sin(2.0 * PI * frequency * 2.0 * t) * 0.16
            (fundamental * 0.34 + fifth + shimmer) * (0.18 + 0.82 * swell)
        }
    }

    fun playShadowPulse(pan: Float = 0f) {
        playPcm(1.1, pan) { t ->
            val bass = sin(2.0 * PI * (72.0 - 28.0 * t) * t) * exp(-t * 2.8)
            val texture = Random.nextDouble(-1.0, 1.0) * exp(-t * 7.0) * 0.12
            bass * 0.65 + texture
        }
    }

    fun playBlackStorm(pan: Float = 0f) {
        var low = 0.0
        playPcm(4.0, pan) { t ->
            val white = Random.nextDouble(-1.0, 1.0)
            low += (white - low) * 0.035
            val swell = (sin(2.0 * PI * 0.22 * t) + 1.0) * 0.5
            val rise = min(1.0, t / 1.5)
            (low * 0.75 + (white - low) * 0.28) * (0.25 + 0.75 * swell) * rise
        }
    }

    /**
     * Plays a local/content/http(s) sample. x is horizontal position (-1..1),
     * distance controls inverse-distance attenuation, and z is reserved for
     * callers that maintain full 3D world coordinates.
     */
    fun playSample(
        source: String,
        volume: Float = 1f,
        x: Float = 0f,
        distance: Float = 1f,
        z: Float = 0f
    ) {
        if (released || source.isBlank()) return
        val safeDistance = max(1f, distance)
        val attenuation = 1f / safeDistance
        val pan = x.coerceIn(-1f, 1f)
        val gain = (volume.coerceIn(0f, 1f) * attenuation * masterVolume).coerceIn(0f, 1f)
        mainHandler.post {
            if (released) return@post
            val player = MediaPlayer()
            activePlayers.add(player)
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                player.setDataSource(appContext, Uri.parse(source))
                player.setOnPreparedListener {
                    val left = gain * if (pan > 0f) 1f - pan else 1f
                    val right = gain * if (pan < 0f) 1f + pan else 1f
                    it.setVolume(left, right)
                    it.start()
                }
                player.setOnCompletionListener {
                    activePlayers.remove(it)
                    it.release()
                }
                player.setOnErrorListener { mp, what, extra ->
                    Log.w(TAG, "Sample playback failed ($what/$extra): $source")
                    activePlayers.remove(mp)
                    mp.release()
                    true
                }
                player.prepareAsync()
            } catch (error: Exception) {
                activePlayers.remove(player)
                player.release()
                Log.w(TAG, "Unable to load audio sample: $source", error)
            }
        }
    }

    private fun playPcm(durationSeconds: Double, pan: Float, sample: (Double) -> Double) {
        if (released) return
        executor.execute {
            if (released) return@execute
            val frames = (sampleRate * durationSeconds).toInt().coerceAtLeast(1)
            val bytes = ByteArray(frames * 2 * 2)
            val safePan = pan.coerceIn(-1f, 1f)
            val master = masterVolume
            for (i in 0 until frames) {
                val t = i.toDouble() / sampleRate
                val envelope = (1.0 - i.toDouble() / frames).coerceIn(0.0, 1.0)
                val value = (sample(t) * envelope * master).coerceIn(-1.0, 1.0)
                val left = value * if (safePan > 0f) 1f - safePan else 1f
                val right = value * if (safePan < 0f) 1f + safePan else 1f
                val offset = i * 4
                val l = (left * Short.MAX_VALUE).toInt().toShort().toInt()
                val r = (right * Short.MAX_VALUE).toInt().toShort().toInt()
                bytes[offset] = l.toByte()
                bytes[offset + 1] = (l shr 8).toByte()
                bytes[offset + 2] = r.toByte()
                bytes[offset + 3] = (r shr 8).toByte()
            }
            if (released || activeTracks.size >= MAX_ACTIVE_TRACKS) return@execute
            var track: AudioTrack? = null
            try {
                val minBuffer = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(bytes.size)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                activeTracks.add(track)
                track.write(bytes, 0, bytes.size)
                if (!released) track.play()
                Thread.sleep((durationSeconds * 1_000.0).toLong() + 100L)
            } catch (error: Exception) {
                Log.w(TAG, "Procedural effect playback failed", error)
            } finally {
                track?.let {
                    activeTracks.remove(it)
                    try { it.stop() } catch (_: Exception) {}
                    it.release()
                }
            }
        }
    }

    fun release() {
        if (released) return
        released = true
        executor.shutdownNow()
        activeTracks.toList().forEach {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        activeTracks.clear()
        mainHandler.post {
            activePlayers.toList().forEach {
                try { it.stop() } catch (_: Exception) {}
                it.release()
            }
            activePlayers.clear()
        }
    }

    companion object {
        private const val TAG = "WarChessAudio"
        private const val MAX_ACTIVE_TRACKS = 8
    }
}
