package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural audio synthesizer for zero-bloat crisp game SFX.
 */
class GameAudioEngine {
    @Volatile var enabled: Boolean = true
    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    fun playGunshot(weapon: WeaponType) {
        if (!enabled) return
        executor.execute {
            when (weapon) {
                WeaponType.AK47 -> playNoiseBurst(durationMs = 95, decay = 28f, gain = 0.24f, toneHz = 120f)
                WeaponType.M4 -> playNoiseBurst(durationMs = 75, decay = 36f, gain = 0.2f, toneHz = 180f)
                WeaponType.SNIPER -> playNoiseBurst(durationMs = 210, decay = 13f, gain = 0.34f, toneHz = 78f)
                WeaponType.KHUKURI -> playToneSweep(startHz = 520f, endHz = 180f, durationMs = 110, gain = 0.22f)
            }
        }
    }

    fun playHitMarker(isKill: Boolean) {
        if (!enabled) return
        executor.execute {
            if (isKill) {
                playDualTone(780f, 1180f, 130, 0.22f)
            } else {
                playToneSweep(1400f, 920f, 45, 0.14f)
            }
        }
    }

    fun playPickup() {
        if (!enabled) return
        executor.execute {
            playDualTone(540f, 880f, 95, 0.16f)
        }
    }

    fun playParachuteDeploy() {
        if (!enabled) return
        executor.execute {
            playNoiseBurst(durationMs = 260, decay = 7f, gain = 0.18f, toneHz = 90f)
        }
    }

    fun playShivaTempleBell() {
        if (!enabled) return
        executor.execute {
            // Resonant Himalayan bronze singing bowl / temple bell harmonic chord
            val durationMs = 1350
            val count = sampleRate * durationMs / 1000
            val buf = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 2.4f) * (1f - exp(-t * 95f))
                val f1 = sin(2.0 * PI * 216.0 * t) * 0.45
                val f2 = sin(2.0 * PI * 432.0 * t) * 0.30
                val f3 = sin(2.0 * PI * 648.0 * t) * 0.16
                val f4 = sin(2.0 * PI * 108.0 * t) * 0.25
                val sample = (f1 + f2 + f3 + f4) * env * 0.35
                buf[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(buf)
        }
    }

    fun playVictoryFanfare() {
        if (!enabled) return
        executor.execute {
            val notes = floatArrayOf(392f, 493.88f, 587.33f, 783.99f)
            notes.forEachIndexed { idx, freq ->
                playToneSweep(freq, freq * 1.01f, if (idx == 3) 340 else 130, 0.2f)
            }
        }
    }

    fun playPlaneJump() {
        if (!enabled) return
        executor.execute {
            playNoiseBurst(durationMs = 320, decay = 5f, gain = 0.16f, toneHz = 110f)
        }
    }

    private fun playNoiseBurst(durationMs: Int, decay: Float, gain: Float, toneHz: Float) {
        val count = sampleRate * durationMs / 1000
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val noise = Random.nextFloat() * 2f - 1f
            val punch = sin(2.0 * PI * toneHz * t).toFloat() * exp(-t * decay * 0.7f)
            val sample = (noise * 0.65f + punch * 0.55f) * env * gain
            buf[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        writePcm(buf)
    }

    private fun playToneSweep(startHz: Float, endHz: Float, durationMs: Int, gain: Float) {
        val count = sampleRate * durationMs / 1000
        val buf = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val frac = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - frac).coerceIn(0f, 1f)
            val sample = sin(phase).toFloat() * env * gain
            buf[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        writePcm(buf)
    }

    private fun playDualTone(hzA: Float, hzB: Float, durationMs: Int, gain: Float) {
        val count = sampleRate * durationMs / 1000
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val frac = i.toFloat() / count
            val freq = if (frac < 0.45f) hzA else hzB
            val env = (1f - frac * 0.7f)
            val sample = sin(2.0 * PI * freq * i / sampleRate).toFloat() * env * gain
            buf[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        writePcm(buf)
    }

    private fun writePcm(samples: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
            track.release()
        } catch (_: Throwable) {
            // Safely ignore on devices without audio sink
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
