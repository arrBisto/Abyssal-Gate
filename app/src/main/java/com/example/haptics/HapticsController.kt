package com.example.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.GameSettings
import kotlin.math.roundToInt

class HapticsController(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var settings: GameSettings = GameSettings()

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
    }

    private fun scaledAmp(baseAmp: Int): Int {
        val scaled = (baseAmp * settings.hapticsIntensity).roundToInt()
        return scaled.coerceIn(1, 255)
    }

    private fun pulse(durationMs: Long, amp: Int) {
        if (!settings.hapticsEnabled || settings.hapticsIntensity <= 0.02f) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, scaledAmp(amp)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun waveform(timings: LongArray, amps: IntArray) {
        if (!settings.hapticsEnabled || settings.hapticsIntensity <= 0.02f) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val scaled = IntArray(amps.size) { i ->
                    if (amps[i] <= 0) 0 else scaledAmp(amps[i])
                }
                v.vibrate(VibrationEffect.createWaveform(timings, scaled, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings.sum().coerceAtMost(600L))
            }
        }
    }

    // Section 4.12 Haptics Map
    fun menuNavTick() = pulse(16L, 55)
    fun purchaseDoubleTick() = waveform(longArrayOf(0, 22, 45, 30), intArrayOf(0, 130, 0, 190))
    fun skillCastPulse() = pulse(28L, 120)
    fun ultHeavyPulse() = waveform(longArrayOf(0, 60, 35, 95), intArrayOf(0, 220, 40, 255))
    fun portalOpenRumble() = waveform(longArrayOf(0, 45, 30, 65, 25, 90), intArrayOf(0, 80, 30, 150, 40, 220))
    fun wardenKillRumble() = waveform(longArrayOf(0, 80, 40, 110, 40, 140), intArrayOf(0, 190, 60, 230, 70, 255))
    fun denyTick() = waveform(longArrayOf(0, 18, 25, 18), intArrayOf(0, 140, 0, 90))
}
