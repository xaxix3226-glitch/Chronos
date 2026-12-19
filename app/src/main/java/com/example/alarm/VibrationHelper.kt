package com.example.alarm

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.VibrationPattern

object VibrationHelper {
    fun vibratePattern(context: Context, pattern: VibrationPattern) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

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

    fun stopVibration(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        vibrator.cancel()
    }
}
