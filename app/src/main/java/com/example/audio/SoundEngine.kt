package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.WeaponType
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-asset procedural sound synthesizer for TAHSIN BATTLE ROYALE.
 * Plays crisp tactical SFX via static PCM AudioTracks on a background executor.
 */
class SoundEngine(private val context: Context) {

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    private val arShotPcm: ShortArray by lazy { synthGunshot(0.11f, 180f, 70f, 0.85f) }
    private val smgShotPcm: ShortArray by lazy { synthGunshot(0.07f, 260f, 110f, 0.72f) }
    private val shotgunPcm: ShortArray by lazy { synthGunshot(0.22f, 120f, 45f, 1.0f) }
    private val sniperPcm: ShortArray by lazy { synthGunshot(0.32f, 95f, 38f, 1.0f) }
    private val pistolPcm: ShortArray by lazy { synthGunshot(0.09f, 240f, 90f, 0.65f) }
    private val hitPcm: ShortArray by lazy { synthToneBurst(0.045f, 1320f, 980f, 0.45f) }
    private val killPcm: ShortArray by lazy { synthChord(0.24f, floatArrayOf(523.25f, 659.25f, 1046.5f), 0.48f) }
    private val reloadPcm: ShortArray by lazy { synthClickSequence() }
    private val pickupPcm: ShortArray by lazy { synthToneBurst(0.12f, 660f, 1040f, 0.4f) }
    private val healPcm: ShortArray by lazy { synthChord(0.35f, floatArrayOf(440f, 554.37f, 659.25f), 0.35f) }
    private val victoryPcm: ShortArray by lazy { synthFanfare(true) }
    private val defeatPcm: ShortArray by lazy { synthFanfare(false) }
    private val uiClickPcm: ShortArray by lazy { synthToneBurst(0.03f, 880f, 620f, 0.25f) }

    fun playWeaponShot(weapon: WeaponType, distanceFactor: Float = 1f) {
        if (!soundEnabled || distanceFactor <= 0.05f) return
        val pcm = when (weapon) {
            WeaponType.ASSAULT_RIFLE -> arShotPcm
            WeaponType.SMG -> smgShotPcm
            WeaponType.SHOTGUN -> shotgunPcm
            WeaponType.SNIPER -> sniperPcm
            WeaponType.PISTOL -> pistolPcm
        }
        playPcm(pcm, distanceFactor.coerceIn(0.08f, 1f))
        if (distanceFactor > 0.9f) vibrate(if (weapon == WeaponType.SHOTGUN || weapon == WeaponType.SNIPER) 32L else 14L)
    }

    fun playHit(isKill: Boolean) {
        if (soundEnabled) {
            playPcm(if (isKill) killPcm else hitPcm, 0.9f)
        }
        if (isKill) vibrate(45L) else vibrate(18L)
    }

    fun playReload() {
        if (soundEnabled) playPcm(reloadPcm, 0.7f)
    }

    fun playPickup() {
        if (soundEnabled) playPcm(pickupPcm, 0.65f)
    }

    fun playHeal() {
        if (soundEnabled) playPcm(healPcm, 0.7f)
    }

    fun playUiClick() {
        if (soundEnabled) playPcm(uiClickPcm, 0.5f)
        vibrate(10L)
    }

    fun playMatchResult(victory: Boolean) {
        if (soundEnabled) playPcm(if (victory) victoryPcm else defeatPcm, 0.9f)
        vibrate(if (victory) 80L else 60L)
    }

    fun playPlayerDamaged() {
        vibrate(38L)
    }

    private fun playPcm(data: ShortArray, volume: Float) {
        executor.execute {
            runCatching {
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.setVolume(volume)
                track.write(data, 0, data.size)
                track.play()
                val sleepMs = (data.size * 1000L / sampleRate) + 40L
                Thread.sleep(sleepMs.coerceAtMost(750L))
                track.stop()
                track.release()
            }
        }
    }

    private fun vibrate(ms: Long) {
        if (!vibrationEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    private fun synthGunshot(durationSec: Float, startHz: Float, endHz: Float, gain: Float): ShortArray {
        val count = (durationSec * sampleRate).toInt()
        val out = ShortArray(count)
        val rng = Random(42)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 6.5f)
            val noiseEnv = exp(-t * 9.5f)
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val punch = sin(phase).toFloat() * env * 0.6f
            val crack = (rng.nextFloat() * 2f - 1f) * noiseEnv * 0.85f
            val sample = ((punch + crack) * gain).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthToneBurst(durationSec: Float, f0: Float, f1: Float, gain: Float): ShortArray {
        val count = (durationSec * sampleRate).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = (1f - t) * (1f - t)
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / sampleRate
            val sample = (sin(phase).toFloat() * env * gain).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthChord(durationSec: Float, freqs: FloatArray, gain: Float): ShortArray {
        val count = (durationSec * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-t * 4.5f)
            var sum = 0f
            for (f in freqs) {
                sum += sin(2.0 * PI * f * i / sampleRate).toFloat()
            }
            val sample = ((sum / freqs.size) * env * gain).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthClickSequence(): ShortArray {
        val count = (0.28f * sampleRate).toInt()
        val out = ShortArray(count)
        val rng = Random(7)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val pulse1 = if (t < 0.08f) exp(-t * 45f) else 0f
            val pulse2 = if (t in 0.55f..0.72f) exp(-(t - 0.55f) * 38f) else 0f
            val v = (rng.nextFloat() * 2f - 1f) * 0.45f * (pulse1 + pulse2)
            out[i] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthFanfare(victory: Boolean): ShortArray {
        val notes = if (victory) {
            floatArrayOf(392f, 523.25f, 659.25f, 783.99f)
        } else {
            floatArrayOf(330f, 293.66f, 261.63f, 220f)
        }
        val seg = (0.14f * sampleRate).toInt()
        val out = ShortArray(seg * notes.size)
        for (n in notes.indices) {
            val f = notes[n]
            for (i in 0 until seg) {
                val t = i.toFloat() / seg
                val env = (1f - t * 0.65f) * (if (t < 0.05f) t / 0.05f else 1f)
                val v = sin(2.0 * PI * f * i / sampleRate).toFloat() * env * 0.42f
                out[n * seg + i] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    fun release() {
        executor.shutdownNow()
    }
}
