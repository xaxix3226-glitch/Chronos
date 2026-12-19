package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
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

object SoundManager {
    val BUILT_IN_SOUNDS = listOf(
        "Cosmic Bell",
        "Morning Radiance",
        "Garden Awakening",
        "Morning Garden Birds",
        "Digital Pulse",
        "Gentle Chimes",
        "Deep Reverie",
        "Ascending Arpeggio",
        "Solar Flute",
        "Zen Bell",
        "Thunder Roar",
        "Classic Bell"
    )

    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var playbackJob: Job? = null

    private var previewPlayer: MediaPlayer? = null
    private var previewTrack: AudioTrack? = null
    private var previewJob: Job? = null

    private val _liveVolumeFlow = MutableStateFlow(0f)
    val liveVolumeFlow: StateFlow<Float> = _liveVolumeFlow.asStateFlow()

    fun enforceAudibleAlarmVolume(context: Context) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(audioAttributes)
                    .build()
                audioManager.requestAudioFocus(focusRequest)
            }
        } catch (e: Exception) {
            Log.w("SoundManager", "Could not enforce stream volume", e)
        }
    }

    fun playAlarmSound(
        context: Context,
        scope: CoroutineScope,
        soundTitle: String,
        soundUri: String?,
        gradualVolume: Boolean,
        startVolume: Float,
        maxVolume: Float,
        gradualDurationSeconds: Int,
        overrideSilentAndDnd: Boolean = true
    ) {
        stopAlarmSound()

        if (overrideSilentAndDnd) {
            enforceAudibleAlarmVolume(context)
        }

        // Custom imported audio playback
        if (!soundUri.isNullOrBlank()) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                            .build()
                    )
                    setDataSource(context, Uri.parse(soundUri))
                    isLooping = true
                    prepare()
                    start()
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    try {
                        val enhancer = LoudnessEnhancer(player.audioSessionId).apply {
                            setTargetGain(1200) // +12dB boost
                            enabled = true
                        }
                        loudnessEnhancer = enhancer
                    } catch (_: Exception) {}
                }

                mediaPlayer = player

                if (gradualVolume) {
                    player.setVolume(startVolume, startVolume)
                    VolumeManagementService.startGradualEscalation(
                        context = context,
                        scope = scope,
                        fadeDurationSeconds = gradualDurationSeconds,
                        startVolumeRatio = startVolume,
                        targetVolumeRatio = maxVolume
                    ) { vol ->
                        _liveVolumeFlow.value = vol
                        try {
                            mediaPlayer?.setVolume(vol, vol)
                        } catch (_: Exception) {}
                    }
                } else {
                    player.setVolume(maxVolume, maxVolume)
                    _liveVolumeFlow.value = maxVolume
                }
                return
            } catch (e: Exception) {
                Log.e("SoundManager", "Error playing custom audio: $soundUri", e)
            }
        }

        // Synthesized tone generation
        val sampleRate = 44100
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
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

        track.play()
        audioTrack = track

        var currentVol = if (gradualVolume) startVolume else maxVolume
        _liveVolumeFlow.value = currentVol

        if (gradualVolume) {
            VolumeManagementService.startGradualEscalation(
                context = context,
                scope = scope,
                fadeDurationSeconds = gradualDurationSeconds,
                startVolumeRatio = startVolume,
                targetVolumeRatio = maxVolume
            ) { vol ->
                currentVol = vol
                _liveVolumeFlow.value = vol
                try {
                    track.setVolume(vol)
                } catch (_: Exception) {}
            }
        }

        val frequencies = when (soundTitle) {
            "Morning Radiance" -> listOf(440.0, 554.37, 659.25, 880.0)
            "Garden Awakening" -> listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
            "Morning Garden Birds" -> listOf(659.25, 880.0, 1046.50, 1318.51, 1567.98)
            "Digital Pulse" -> listOf(880.0, 1046.50, 1318.51)
            "Gentle Chimes" -> listOf(523.25, 659.25, 783.99, 1046.50)
            "Deep Reverie" -> listOf(220.0, 277.18, 329.63, 440.0)
            "Ascending Arpeggio" -> listOf(349.23, 440.0, 523.25, 698.46)
            "Solar Flute" -> listOf(587.33, 739.99, 880.0, 1174.66)
            "Zen Bell" -> listOf(432.0, 864.0)
            "Thunder Roar" -> listOf(150.0, 220.0, 300.0)
            "Classic Bell" -> listOf(800.0, 960.0)
            else -> listOf(587.33, 880.0, 1174.66)
        }

        playbackJob = scope.launch(Dispatchers.Default) {
            val shortBuffer = ShortArray(bufferSize / 2)
            var phase = 0.0

            while (isActive) {
                val freq = frequencies[((System.currentTimeMillis() / 400) % frequencies.size).toInt()]
                val phaseIncrement = 2.0 * Math.PI * freq / sampleRate

                for (i in shortBuffer.indices) {
                    val sample = sin(phase) * currentVol
                    shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    phase += phaseIncrement
                    if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI
                }

                track.write(shortBuffer, 0, shortBuffer.size)
            }
        }
    }

    fun stopAlarmSound() {
        playbackJob?.cancel()
        playbackJob = null
        VolumeManagementService.stop()

        try {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        } catch (_: Exception) {}
        loudnessEnhancer = null

        try {
            audioTrack?.let {
                if (it.state == AudioTrack.STATE_INITIALIZED) {
                    it.stop()
                    it.release()
                }
            }
        } catch (_: Exception) {}
        audioTrack = null

        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
        _liveVolumeFlow.value = 0f
    }

    fun playPreview(context: Context, scope: CoroutineScope, soundTitle: String, soundUri: String?) {
        stopPreview()

        if (!soundUri.isNullOrBlank()) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(context, Uri.parse(soundUri))
                    isLooping = false
                    setVolume(0.85f, 0.85f)
                    prepare()
                    start()
                }
                previewPlayer = player
                previewJob = scope.launch {
                    delay(7000)
                    stopPreview()
                }
                return
            } catch (e: Exception) {
                Log.e("SoundManager", "Preview custom error: $soundUri", e)
            }
        }

        val sampleRate = 44100
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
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
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        track.play()
        previewTrack = track

        val frequencies = when (soundTitle) {
            "Morning Radiance" -> listOf(440.0, 554.37, 659.25, 880.0)
            "Garden Awakening" -> listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
            "Morning Garden Birds" -> listOf(659.25, 880.0, 1046.50, 1318.51, 1567.98)
            "Digital Pulse" -> listOf(880.0, 1046.50, 1318.51)
            "Gentle Chimes" -> listOf(523.25, 659.25, 783.99, 1046.50)
            "Deep Reverie" -> listOf(220.0, 277.18, 329.63, 440.0)
            "Ascending Arpeggio" -> listOf(349.23, 440.0, 523.25, 698.46)
            "Solar Flute" -> listOf(587.33, 739.99, 880.0, 1174.66)
            "Zen Bell" -> listOf(432.0, 864.0)
            "Thunder Roar" -> listOf(150.0, 220.0, 300.0)
            "Classic Bell" -> listOf(800.0, 960.0)
            else -> listOf(587.33, 880.0, 1174.66)
        }

        previewJob = scope.launch(Dispatchers.Default) {
            val shortBuffer = ShortArray(bufferSize / 2)
            var phase = 0.0
            val startTime = System.currentTimeMillis()

            while (isActive && System.currentTimeMillis() - startTime < 6000) {
                val freq = frequencies[((System.currentTimeMillis() / 350) % frequencies.size).toInt()]
                val phaseIncrement = 2.0 * Math.PI * freq / sampleRate

                for (i in shortBuffer.indices) {
                    val sample = sin(phase) * 0.75
                    shortBuffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                    phase += phaseIncrement
                    if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI
                }
                track.write(shortBuffer, 0, shortBuffer.size)
            }
            stopPreview()
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null

        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {}
        previewPlayer = null

        try {
            previewTrack?.let {
                it.stop()
                it.release()
            }
        } catch (_: Exception) {}
        previewTrack = null
    }
}
