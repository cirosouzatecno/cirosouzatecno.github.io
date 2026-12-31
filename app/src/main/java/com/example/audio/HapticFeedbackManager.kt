package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticFeedbackManager(context: Context) {
    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.applicationContext.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun vibrateClick() {
        vibrateOneShot(durationMs = 18L, amplitude = 85)
    }

    fun vibrateSpinStart() {
        vibrateWaveform(
            timings = longArrayOf(0L, 28L, 22L, 38L),
            amplitudes = intArrayOf(0, 120, 0, 160)
        )
    }

    fun vibrateReelTick() {
        vibrateOneShot(durationMs = 10L, amplitude = 55)
    }

    fun vibrateReelStop(columnIndex: Int) {
        val amp = (135 + columnIndex * 28).coerceAtMost(210)
        vibrateOneShot(durationMs = 30L, amplitude = amp)
    }

    fun vibrateBrakeAll() {
        vibrateWaveform(
            timings = longArrayOf(0L, 48L, 18L, 28L),
            amplitudes = intArrayOf(0, 235, 0, 145)
        )
    }

    fun vibrateError() {
        vibrateWaveform(
            timings = longArrayOf(0L, 40L, 35L, 55L),
            amplitudes = intArrayOf(0, 150, 0, 170)
        )
    }

    fun vibrateSmallWin() {
        vibrateWaveform(
            timings = longArrayOf(0L, 45L, 40L, 70L),
            amplitudes = intArrayOf(0, 165, 0, 215)
        )
    }

    fun vibrateBigWin() {
        vibrateWaveform(
            timings = longArrayOf(0L, 55L, 35L, 65L, 35L, 110L, 45L, 140L),
            amplitudes = intArrayOf(0, 180, 0, 210, 0, 240, 0, 255)
        )
    }

    fun vibrateBonus() {
        vibrateWaveform(
            timings = longArrayOf(0L, 60L, 35L, 60L, 35L, 90L, 40L, 160L),
            amplitudes = intArrayOf(0, 190, 0, 220, 0, 245, 0, 255)
        )
    }

    fun vibrateTripleTigerMultiplier() {
        vibrateWaveform(
            timings = longArrayOf(0L, 45L, 30L, 65L, 30L, 95L, 35L, 140L, 40L, 200L),
            amplitudes = intArrayOf(0, 175, 0, 205, 0, 235, 0, 250, 0, 255)
        )
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return@runCatching
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return@runCatching
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (v.hasAmplitudeControl()) {
                    v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    v.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        }
    }
}
