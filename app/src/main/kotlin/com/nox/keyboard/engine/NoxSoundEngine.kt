package com.nox.keyboard.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-asset procedural key-sound synthesizer for Nox Keyboard.
 * Generates crisp, ultra-low-latency Mechanical Blue Switch, Water Drop,
 * Classic Typewriter, and Soft Bubble Pop sounds in pure Kotlin PCM!
 */
object NoxSoundEngine {

    data class SoundPack(val id: String, val label: String)

    val packs = listOf(
        SoundPack("system", "System"),
        SoundPack("mechanical", "Mechanical"),
        SoundPack("water", "Water Drop"),
        SoundPack("typewriter", "Typewriter"),
        SoundPack("soft_pop", "Soft Pop")
    )

    private const val SAMPLE_RATE = 22050
    private val pcmCache = HashMap<String, ShortArray>()

    fun play(packId: String, volumePercent: Int, isFunctional: Boolean) {
        val key = "${packId}_${if (isFunctional) 1 else 0}"
        val samples = pcmCache.getOrPut(key) { synthesize(packId, isFunctional) }
        val gain = (volumePercent.coerceIn(5, 100) / 100f)

        Thread {
            runCatching {
                val byteCount = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount.coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.setVolume(gain)
                track.play()
                Thread.sleep(65L)
                track.stop()
                track.release()
            }
        }.start()
    }

    private fun synthesize(packId: String, isFunctional: Boolean): ShortArray {
        val durationMs = when (packId) {
            "water" -> 42
            "typewriter" -> 36
            "mechanical" -> 26
            else -> 28
        }
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val v = when (packId) {
                "mechanical" -> {
                    // Crisp tactile Blue Switch click + subtle low thock
                    val clickFreq = if (isFunctional) 1950.0 else 2550.0
                    val thockFreq = if (isFunctional) 220.0 else 310.0
                    val env1 = exp(-t * 210.0)
                    val env2 = exp(-t * 95.0)
                    val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 320.0) * 0.45
                    sin(2.0 * PI * clickFreq * t) * env1 * 0.55 +
                        sin(2.0 * PI * thockFreq * t) * env2 * 0.45 + noise
                }
                "water" -> {
                    // Rising resonant water droplet chirp
                    val baseF = if (isFunctional) 480.0 else 640.0
                    val freq = baseF + t * 14500.0
                    val env = exp(-t * 88.0) * (1.0 - exp(-t * 500.0))
                    sin(2.0 * PI * freq * t) * env * 0.9
                }
                "typewriter" -> {
                    // Punchy vintage typewriter metal clack
                    val f1 = if (isFunctional) 780.0 else 1120.0
                    val env = exp(-t * 140.0)
                    val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 190.0) * 0.65
                    sin(2.0 * PI * f1 * t) * env * 0.5 + noise
                }
                else -> {
                    // Soft modern bubble pop
                    val f = if (isFunctional) 420.0 else 560.0
                    val env = exp(-t * 130.0)
                    sin(2.0 * PI * (f + t * 2200.0) * t) * env * 0.78
                }
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.75).toInt().toShort()
        }
        return out
    }
}
