package com.example.alarm

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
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
import java.io.File

class AudioRecorderManager(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tempRecordFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlayingPreview = MutableStateFlow(false)
    val isPlayingPreview: StateFlow<Boolean> = _isPlayingPreview.asStateFlow()

    private val _recordingDurationMillis = MutableStateFlow(0L)
    val recordingDurationMillis: StateFlow<Long> = _recordingDurationMillis.asStateFlow()

    private val _amplitudeFraction = MutableStateFlow(0f)
    val amplitudeFraction: StateFlow<Float> = _amplitudeFraction.asStateFlow()

    private var tickerJob: Job? = null

    fun startRecording(scope: CoroutineScope): Boolean {
        stopPlaybackPreview()
        try {
            val cacheDir = context.cacheDir
            tempRecordFile = File(cacheDir, "temp_voice_rec_${System.currentTimeMillis()}.m4a")

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(tempRecordFile?.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            _isRecording.value = true
            _recordingDurationMillis.value = 0L

            tickerJob?.cancel()
            tickerJob = scope.launch(Dispatchers.Default) {
                val startTime = System.currentTimeMillis()
                while (isActive && _isRecording.value) {
                    val elapsed = System.currentTimeMillis() - startTime
                    _recordingDurationMillis.value = elapsed

                    try {
                        val maxAmp = mediaRecorder?.maxAmplitude ?: 0
                        val fraction = (maxAmp / 32767f).coerceIn(0f, 1f)
                        _amplitudeFraction.value = fraction
                    } catch (_: Exception) {}

                    // Auto-stop after 60 seconds (max ringtone duration)
                    if (elapsed >= 60000L) {
                        launch(Dispatchers.Main) {
                            stopRecording()
                        }
                        break
                    }
                    delay(80)
                }
            }
            return true
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error starting recording", e)
            cleanupRecorder()
            return false
        }
    }

    fun stopRecording(): File? {
        tickerJob?.cancel()
        tickerJob = null
        _isRecording.value = false
        _amplitudeFraction.value = 0f

        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.w("AudioRecorderManager", "Error stopping recorder", e)
        }
        mediaRecorder = null
        return tempRecordFile
    }

    fun startPlaybackPreview(onCompletion: () -> Unit = {}) {
        val file = tempRecordFile ?: return
        if (!file.exists()) return

        stopPlaybackPreview()

        try {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    _isPlayingPreview.value = false
                    onCompletion()
                }
                start()
            }
            mediaPlayer = player
            _isPlayingPreview.value = true
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error previewing recording", e)
            _isPlayingPreview.value = false
        }
    }

    fun stopPlaybackPreview() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
        _isPlayingPreview.value = false
    }

    fun saveRecordedTone(title: String): CustomTone? {
        val file = tempRecordFile ?: return null
        if (!file.exists() || file.length() == 0L) return null
        val saved = CustomToneManager.saveRecordedTone(context, file, title)
        // Clean up temp file
        try { file.delete() } catch (_: Exception) {}
        tempRecordFile = null
        return saved
    }

    fun cleanup() {
        stopRecording()
        stopPlaybackPreview()
        try { tempRecordFile?.delete() } catch (_: Exception) {}
        tempRecordFile = null
    }

    private fun cleanupRecorder() {
        tickerJob?.cancel()
        try { mediaRecorder?.release() } catch (_: Exception) {}
        mediaRecorder = null
        _isRecording.value = false
    }
}
