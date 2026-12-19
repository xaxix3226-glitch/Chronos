package com.example.alarm

import android.content.Context
import android.media.AudioManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object VolumeManagementService {
    private var volumeJob: Job? = null
    private val _volumePercentage = MutableStateFlow(0)
    val volumePercentage: StateFlow<Int> = _volumePercentage.asStateFlow()

    private val _isSurgePhase = MutableStateFlow(false)
    val isSurgePhase: StateFlow<Boolean> = _isSurgePhase.asStateFlow()

    private val _statusText = MutableStateFlow("Normal")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    fun startGradualEscalation(
        context: Context,
        scope: CoroutineScope,
        fadeDurationSeconds: Int = 60,
        startVolumeRatio: Float = 0.35f,
        targetVolumeRatio: Float = 1.0f,
        onVolumeUpdate: (Float) -> Unit
    ) {
        stop()
        val duration = fadeDurationSeconds.coerceIn(10, 1800)

        volumeJob = scope.launch {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val maxStreamVolume = audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 15

            var elapsed = 0
            while (isActive && elapsed <= duration) {
                val progress = elapsed.toFloat() / duration.toFloat()

                val currentVol = startVolumeRatio + (targetVolumeRatio - startVolumeRatio) * progress
                val pct = (currentVol * 100).toInt()
                _volumePercentage.value = pct

                if (progress >= 0.8f) {
                    _isSurgePhase.value = true
                    _statusText.value = "Peak Volume Surge (${pct}%)"
                } else {
                    _isSurgePhase.value = false
                    _statusText.value = "Gentle Fade-In (${pct}%)"
                }

                try {
                    val streamVal = ((currentVol) * maxStreamVolume).toInt().coerceIn(1, maxStreamVolume)
                    audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, streamVal, 0)
                } catch (_: Exception) {}

                onVolumeUpdate(currentVol)

                delay(1000)
                elapsed++
            }
        }
    }

    fun stop() {
        volumeJob?.cancel()
        volumeJob = null
        _volumePercentage.value = 0
        _isSurgePhase.value = false
        _statusText.value = "Idle"
    }
}
