package com.example.alarm

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.VibrationPattern

object VibrationHelper {
    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun timingsFor(pattern: VibrationPattern): LongArray = when (pattern) {
        VibrationPattern.CONSTANT -> longArrayOf(0, 600)
        VibrationPattern.PULSE -> longArrayOf(0, 300, 200, 300)
        VibrationPattern.HEARTBEAT -> longArrayOf(0, 150, 100, 150)
        VibrationPattern.GRADUAL -> longArrayOf(0, 100, 150, 250, 150, 450)
        VibrationPattern.EARTHQUAKE -> longArrayOf(0, 50, 50, 100, 50, 200, 50, 350)
    }

    fun vibratePattern(context: Context, pattern: VibrationPattern) {
        val vibrator = getVibrator(context) ?: return
        val timings = when (pattern) {
            VibrationPattern.CONSTANT -> longArrayOf(0, 1000, 200)
            VibrationPattern.PULSE -> longArrayOf(0, 300, 200, 300, 200)
            VibrationPattern.HEARTBEAT -> longArrayOf(0, 150, 100, 150, 600)
            VibrationPattern.GRADUAL -> longArrayOf(0, 100, 200, 300, 200, 500, 200)
            VibrationPattern.EARTHQUAKE -> longArrayOf(0, 50, 50, 100, 50, 200, 50, 400, 100)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, 0)
        }
    }

    fun vibrateOneCycle(context: Context, pattern: VibrationPattern) {
        val vibrator = getVibrator(context) ?: return
        vibrator.cancel()
        val timings = timingsFor(pattern)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }

    fun stopVibration(context: Context) {
        getVibrator(context)?.cancel()
    }
}
