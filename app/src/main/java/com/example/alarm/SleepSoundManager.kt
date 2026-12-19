package com.example.alarm

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

data class SleepSound(
    val id: String,
    val name: String,
    val icon: String,
    val description: String
)

object SleepSoundManager {
    val AVAILABLE_SOUNDS = listOf(
        SleepSound("garden_night", "Garden Night", "🌱", "Crickets, evening breeze, and night serenity"),
        SleepSound("gentle_rain", "Gentle Rain", "🌧️", "Calming raindrops on the window"),
        SleepSound("ocean_waves", "Ocean Waves", "🌊", "Rhythmic ocean swell and tides"),
        SleepSound("campfire", "Campfire Glow", "🔥", "Warm embers and soothing crackles"),
        SleepSound("white_noise", "Cosmic White Noise", "🌌", "Steady restorative ambient noise"),
        SleepSound("forest_breeze", "Forest Stream", "🍃", "Peaceful brook and gentle canopy")
    )

    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private var timerJob: Job? = null

    private val _currentPlayingSound = MutableStateFlow<String?>(null)
    val currentPlayingSound: StateFlow<String?> = _currentPlayingSound.asStateFlow()

    private val _sleepTimerRemainingSeconds = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingSeconds: StateFlow<Long?> = _sleepTimerRemainingSeconds.asStateFlow()

    private val _soundVolume = MutableStateFlow(0.7f)
    val soundVolume: StateFlow<Float> = _soundVolume.asStateFlow()

    fun setVolume(volume: Float) {
        val safeVol = volume.coerceIn(0.05f, 1.0f)
        _soundVolume.value = safeVol
        try {
            audioTrack?.setVolume(safeVol)
        } catch (_: Exception) {}
    }

    fun playSleepSound(
        scope: CoroutineScope,
        soundId: String,
        timerMinutes: Int = 30
    ) {
        stopSleepSound()

        val sampleRate = 44100
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) * 2

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.setVolume(_soundVolume.value)
            track.play()
            audioTrack = track
            _currentPlayingSound.value = soundId

            playbackJob = scope.launch(Dispatchers.Default) {
                val shortBuffer = ShortArray(bufferSize / 2)
                var phase1 = 0.0
                var phase2 = 0.0
                var surgePhase = 0.0
                val random = Random(42)

                while (isActive) {
                    val currentVol = _soundVolume.value

                    when (soundId) {
                        "garden_night" -> {
                            // High gentle frequency crickets chirps + low ambient rustle
                            surgePhase += 0.0003
                            val chirpMod = (sin(surgePhase * 15.0) > 0.4)
                            val lowMod = 0.2 + 0.1 * sin(surgePhase * 2.0)

                            for (i in shortBuffer.indices) {
                                phase1 += 2.0 * Math.PI * 4500.0 / sampleRate
                                phase2 += 2.0 * Math.PI * 180.0 / sampleRate
                                if (phase1 > 2.0 * Math.PI) phase1 -= 2.0 * Math.PI
                                if (phase2 > 2.0 * Math.PI) phase2 -= 2.0 * Math.PI

                                val cricket = if (chirpMod) sin(phase1) * 0.12 else 0.0
                                val wind = sin(phase2) * lowMod * 0.2
                                val sample = (cricket + wind) * currentVol
                                shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        "gentle_rain" -> {
                            // Filtered white noise with random droplet impulses
                            for (i in shortBuffer.indices) {
                                val noise = (random.nextFloat() * 2f - 1f) * 0.3f
                                val droplet = if (random.nextInt(1200) == 0) (random.nextFloat() * 0.5f) else 0f
                                val sample = (noise + droplet) * currentVol
                                shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        "ocean_waves" -> {
                            // Swelling periodic noise mimicking ocean tides
                            surgePhase += 0.00015
                            val swell = (0.2 + 0.6 * (0.5 + 0.5 * sin(surgePhase))).toFloat()
                            for (i in shortBuffer.indices) {
                                val noise = (random.nextFloat() * 2f - 1f) * swell * 0.4f
                                val sample = noise * currentVol
                                shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        "campfire" -> {
                            // Warm low drone + crackle impulses
                            for (i in shortBuffer.indices) {
                                phase1 += 2.0 * Math.PI * 120.0 / sampleRate
                                if (phase1 > 2.0 * Math.PI) phase1 -= 2.0 * Math.PI
                                val drone = sin(phase1) * 0.15
                                val crackle = if (random.nextInt(900) == 0) (random.nextFloat() * 0.6) else 0.0
                                val sample = (drone + crackle) * currentVol
                                shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        else -> {
                            // Pure comforting white/pink noise
                            for (i in shortBuffer.indices) {
                                val noise = (random.nextFloat() * 2f - 1f) * 0.25f
                                val sample = noise * currentVol
                                shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                    }

                    track.write(shortBuffer, 0, shortBuffer.size)
                }
            }

            // Sleep Timer countdown
            if (timerMinutes > 0) {
                var remaining = timerMinutes * 60L
                _sleepTimerRemainingSeconds.value = remaining

                timerJob?.cancel()
                timerJob = scope.launch(Dispatchers.Default) {
                    while (isActive && remaining > 0) {
                        delay(1000)
                        remaining--
                        _sleepTimerRemainingSeconds.value = remaining
                    }
                    launch(Dispatchers.Main) {
                        stopSleepSound()
                    }
                }
            } else {
                _sleepTimerRemainingSeconds.value = null
            }
        } catch (e: Exception) {
            Log.e("SleepSoundManager", "Error playing sleep sound", e)
            stopSleepSound()
        }
    }

    fun stopSleepSound() {
        playbackJob?.cancel()
        playbackJob = null
        timerJob?.cancel()
        timerJob = null

        try {
            audioTrack?.let {
                if (it.state == AudioTrack.STATE_INITIALIZED) {
                    it.stop()
                    it.release()
                }
            }
        } catch (_: Exception) {}
        audioTrack = null
        _currentPlayingSound.value = null
        _sleepTimerRemainingSeconds.value = null
    }
}
