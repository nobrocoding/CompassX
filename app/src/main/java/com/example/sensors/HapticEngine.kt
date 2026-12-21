package com.example.sensors

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.HapticIntensity

class HapticEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playTick(intensity: HapticIntensity) {
        pulse(durationMs = intensity.durationMs, amplitude = intensity.amplitude)
    }

    fun playCardinalSnap(intensity: HapticIntensity) {
        pulse(
            durationMs = (intensity.durationMs + 8L).coerceAtMost(35L),
            amplitude = (intensity.amplitude + 25).coerceAtMost(255),
        )
    }

    fun playLevelLock(intensity: HapticIntensity) {
        pulse(
            durationMs = (intensity.durationMs + 12L).coerceAtMost(40L),
            amplitude = (intensity.amplitude + 20).coerceAtMost(255),
        )
    }

    fun playBearingLock(intensity: HapticIntensity) {
        pulse(
            durationMs = (intensity.durationMs + 10L).coerceAtMost(36L),
            amplitude = (intensity.amplitude + 30).coerceAtMost(255),
        )
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }
}
