package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-dependency procedural audio engine for Survival World.
 * Generates eerie dark ambient survival drone music + punchy retro pixel SFX
 * (shotgun boom, pistol crack, rifle burst, melee swing, reload click, zombie hit, hurt, chop, step).
 */
class SoundEngine {
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile private var released: Boolean = false

    private val sampleRate = 22050
    private var musicThread: Thread? = null

    enum class Sfx {
        SHOOT_PISTOL,
        SHOOT_SHOTGUN,
        SHOOT_RIFLE,
        MELEE_SWING,
        ZOMBIE_HIT,
        ZOMBIE_DOWN,
        RELOAD,
        CHOP,
        PICKUP,
        HURT,
        DOOR,
        UI_TICK
    }

    fun startMusic() {
        if (musicThread?.isAlive == true || released) return
        musicThread = thread(start = true, isDaemon = true, name = "sw-ambient-music") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@thread
            }

            try {
                track.play()
                val chunk = ShortArray(2048)
                var sampleIdx = 0L
                val rng = Random(77)
                // Eerie minor ambient notes (Hz): A1, E2, F2, D2, G#2 (creepy tritone-ish tension)
                val melody = doubleArrayOf(110.0, 130.81, 103.83, 98.0, 116.54, 82.41)
                var windFilter = 0.0

                while (!released) {
                    if (!musicEnabled) {
                        Thread.sleep(150)
                        continue
                    }
                    for (i in chunk.indices) {
                        val t = sampleIdx.toDouble() / sampleRate
                        // Slow shifting bass drone
                        val droneFreq = 55.0 + sin(t * 0.14) * 1.6
                        val drone = sin(2.0 * PI * droneFreq * t) * 0.16 +
                            sin(2.0 * PI * (droneFreq * 1.503) * t) * 0.09 // slightly detuned eerie fifth

                        // Filtered creepy night wind
                        val white = rng.nextDouble(-1.0, 1.0)
                        windFilter = windFilter * 0.985 + white * 0.015
                        val wind = windFilter * (0.28 + 0.14 * sin(t * 0.27))

                        // Distant haunted chime every ~4.5 seconds
                        val chimeCycle = t % 4.5
                        val chimeIdx = ((t / 4.5).toInt()) % melody.size
                        val chimeEnv = if (chimeCycle < 2.2) exp(-chimeCycle * 2.2) else 0.0
                        val chimeFreq = melody[chimeIdx] * 2.0
                        val chime = (sin(2.0 * PI * chimeFreq * t) + 0.35 * sin(2.0 * PI * chimeFreq * 1.997 * t)) * chimeEnv * 0.11

                        // Subtle heartbeat-like distant low pulse
                        val pulsePhase = t % 2.4
                        val pulseEnv = if (pulsePhase < 0.22) exp(-pulsePhase * 18.0) else 0.0
                        val pulse = sin(2.0 * PI * 42.0 * t) * pulseEnv * 0.14

                        val mix = ((drone + wind + chime + pulse) * 0.55).coerceIn(-0.95, 0.95)
                        chunk[i] = (mix * Short.MAX_VALUE).toInt().toShort()
                        sampleIdx++
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {
                // Swallow cleanly on teardown / headless JVM
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun play(sfx: Sfx) {
        if (!sfxEnabled || released) return
        thread(start = true, isDaemon = true, name = "sw-sfx-${sfx.name}") {
            val samples = synthesize(sfx)
            if (samples.isEmpty()) return@thread
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (_: Exception) {
                return@thread
            }
            try {
                track.write(samples, 0, samples.size)
                track.play()
                val ms = (samples.size * 1000L / sampleRate) + 40L
                Thread.sleep(ms)
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun synthesize(sfx: Sfx): ShortArray {
        val durSec = when (sfx) {
            Sfx.SHOOT_SHOTGUN -> 0.34
            Sfx.SHOOT_PISTOL -> 0.17
            Sfx.SHOOT_RIFLE -> 0.12
            Sfx.MELEE_SWING -> 0.14
            Sfx.ZOMBIE_HIT -> 0.18
            Sfx.ZOMBIE_DOWN -> 0.30
            Sfx.RELOAD -> 0.28
            Sfx.CHOP -> 0.13
            Sfx.PICKUP -> 0.14
            Sfx.HURT -> 0.22
            Sfx.DOOR -> 0.22
            Sfx.UI_TICK -> 0.05
        }
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(sfx.ordinal * 1337 + System.nanoTime().toInt())

        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / n
            val v = when (sfx) {
                Sfx.SHOOT_SHOTGUN -> {
                    val boom = sin(2.0 * PI * (120.0 - p * 85.0) * t) * exp(-t * 9.0)
                    val blast = rng.nextDouble(-1.0, 1.0) * exp(-t * 7.5)
                    (boom * 0.65 + blast * 0.72) * 0.9
                }
                Sfx.SHOOT_PISTOL -> {
                    val crack = rng.nextDouble(-1.0, 1.0) * exp(-t * 22.0)
                    val punch = sin(2.0 * PI * (240.0 - p * 170.0) * t) * exp(-t * 24.0)
                    (crack * 0.6 + punch * 0.6) * 0.78
                }
                Sfx.SHOOT_RIFLE -> {
                    val snap = rng.nextDouble(-1.0, 1.0) * exp(-t * 28.0)
                    val body = sin(2.0 * PI * (310.0 - p * 200.0) * t) * exp(-t * 32.0)
                    (snap * 0.55 + body * 0.55) * 0.7
                }
                Sfx.MELEE_SWING -> {
                    val whoosh = rng.nextDouble(-1.0, 1.0) * sin(PI * p) * 0.35
                    val hum = sin(2.0 * PI * (180.0 - p * 90.0) * t) * sin(PI * p) * 0.25
                    whoosh + hum
                }
                Sfx.ZOMBIE_HIT -> {
                    val splat = rng.nextDouble(-1.0, 1.0) * exp(-t * 16.0) * 0.55
                    val thud = sin(2.0 * PI * (110.0 - p * 55.0) * t) * exp(-t * 18.0) * 0.6
                    (splat + thud) * 0.72
                }
                Sfx.ZOMBIE_DOWN -> {
                    val groan = sin(2.0 * PI * (95.0 - p * 48.0 + sin(t * 28.0) * 6.0) * t) * exp(-t * 5.0)
                    val crunch = rng.nextDouble(-1.0, 1.0) * exp(-t * 10.0) * 0.35
                    (groan * 0.65 + crunch) * 0.7
                }
                Sfx.RELOAD -> {
                    val click1 = if (t < 0.06) sin(2.0 * PI * 920.0 * t) * exp(-t * 45.0) else 0.0
                    val click2 = if (t in 0.14..0.22) sin(2.0 * PI * 1240.0 * (t - 0.14)) * exp(-(t - 0.14) * 40.0) else 0.0
                    (click1 + click2) * 0.65
                }
                Sfx.CHOP -> {
                    val thunk = sin(2.0 * PI * (190.0 - p * 110.0) * t) * exp(-t * 25.0)
                    val chip = rng.nextDouble(-1.0, 1.0) * exp(-t * 35.0) * 0.35
                    (thunk * 0.65 + chip) * 0.65
                }
                Sfx.PICKUP -> {
                    val f = if (t < 0.06) 520.0 else 780.0
                    sin(2.0 * PI * f * t) * exp(-t * 18.0) * 0.45
                }
                Sfx.HURT -> {
                    val thud = sin(2.0 * PI * (140.0 - p * 90.0) * t) * exp(-t * 12.0)
                    val rasp = rng.nextDouble(-1.0, 1.0) * exp(-t * 18.0) * 0.3
                    (thud * 0.75 + rasp) * 0.8
                }
                Sfx.DOOR -> {
                    val creak = sin(2.0 * PI * (260.0 + sin(t * 24.0) * 40.0) * t) * (1.0 - p) * 0.35
                    creak
                }
                Sfx.UI_TICK -> sin(2.0 * PI * 860.0 * t) * exp(-t * 70.0) * 0.25
            }
            out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun release() {
        released = true
        musicThread?.interrupt()
        musicThread = null
    }
}
