package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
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
    private const val TAG = "SoundManager"
    private const val SYNTH_SAMPLE_RATE = 44100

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

    private val playerLock = Any()

    @Volatile
    private var isAlarmPlaying = false
    @Volatile
    private var currentVolume = 1.0f
    @Volatile
    private var usingMediaPlayer = false
    @Volatile
    private var activeSoundUri: String? = null
    @Volatile
    private var activeBluetoothDeviceId: Int? = null

    private var activeAppContext: Context? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var callbackAudioManager: AudioManager? = null

    private var speakerAudioTrack: AudioTrack? = null
    private var btAudioTrack: AudioTrack? = null
    private var speakerMediaPlayer: MediaPlayer? = null
    private var btMediaPlayer: MediaPlayer? = null
    private var speakerLoudnessEnhancer: LoudnessEnhancer? = null
    private var btLoudnessEnhancer: LoudnessEnhancer? = null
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
            Log.w(TAG, "Could not enforce stream volume", e)
        }
    }

    private fun isBluetoothOutputDevice(device: AudioDeviceInfo): Boolean {
        if (!device.isSink) return false
        return when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
            else -> {
                val isHearingAid = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    device.type == AudioDeviceInfo.TYPE_HEARING_AID
                val isBleAudio = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                isHearingAid || isBleAudio
            }
        }
    }

    private fun bluetoothPriority(device: AudioDeviceInfo): Int {
        return when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> 0
            else -> when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER -> 1
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET -> 2
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    device.type == AudioDeviceInfo.TYPE_HEARING_AID -> 3
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> 4
                else -> 5
            }
        }
    }

    private fun findSpeakerDevice(audioManager: AudioManager): AudioDeviceInfo? {
        return try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .firstOrNull { it.isSink && it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query speaker device", e)
            null
        }
    }

    private fun findBluetoothOutputDevice(audioManager: AudioManager): AudioDeviceInfo? {
        return try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter { isBluetoothOutputDevice(it) }
                .minByOrNull { bluetoothPriority(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query Bluetooth output devices", e)
            null
        }
    }

    private fun createAlarmMediaPlayer(
        context: Context,
        soundUri: String,
        preferredDevice: AudioDeviceInfo?,
        volume: Float,
        seekToPositionMs: Int = 0
    ): Pair<MediaPlayer, LoudnessEnhancer?> {
        val segment = CustomToneManager.getSegment(context, soundUri)
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                    .build()
            )
            setDataSource(context, Uri.parse(soundUri))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && preferredDevice != null) {
                try {
                    setPreferredDevice(preferredDevice)
                } catch (e: Exception) {
                    Log.w(TAG, "Could not set preferred device on MediaPlayer: ${preferredDevice.type}", e)
                }
            }
            isLooping = segment == null
            prepare()
            val startAt = maxOf(seekToPositionMs, segment?.first ?: 0)
            if (startAt > 0) {
                try {
                    seekTo(startAt.toLong(), MediaPlayer.SEEK_CLOSEST)
                } catch (_: Exception) {}
            }
            setVolume(volume, volume)
            start()
        }

        val enhancer = try {
            LoudnessEnhancer(player.audioSessionId).apply {
                setTargetGain(1200) // +12dB boost
                enabled = true
            }
        } catch (_: Exception) {
            null
        }

        if (segment != null) loopSegment(player, segment.first, segment.second)

        return player to enhancer
    }

    private fun loopSegment(player: MediaPlayer, startMs: Int, endMs: Int) {
        val restart = {
            player.seekTo(startMs.toLong(), MediaPlayer.SEEK_CLOSEST)
            player.start()
        }
        // Covers a part that runs to the very end of the file
        player.setOnCompletionListener { restart() }
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed(object : Runnable {
            override fun run() {
                // Stop watching once this player has been replaced or released
                if (player !== speakerMediaPlayer && player !== btMediaPlayer) return
                try {
                    if (player.currentPosition >= endMs) restart()
                } catch (_: Exception) {
                    return
                }
                handler.postDelayed(this, 100L)
            }
        }, 100L)
    }

    private fun createAlarmAudioTrack(
        bufferSize: Int,
        preferredDevice: AudioDeviceInfo?,
        volume: Float
    ): AudioTrack {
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
                    .setSampleRate(SYNTH_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (preferredDevice != null) {
            try {
                track.setPreferredDevice(preferredDevice)
            } catch (e: Exception) {
                Log.w(TAG, "Could not set preferred device on AudioTrack: ${preferredDevice.type}", e)
            }
        }

        try {
            track.setVolume(volume)
        } catch (_: Exception) {}

        track.play()
        return track
    }

    private fun isBluetoothPlayerActive(): Boolean {
        return synchronized(playerLock) {
            if (usingMediaPlayer) btMediaPlayer != null else btAudioTrack != null
        }
    }

    private fun startBluetoothPlayer(btDevice: AudioDeviceInfo) {
        if (!isAlarmPlaying) return
        val appContext = activeAppContext ?: return

        synchronized(playerLock) {
            if (activeBluetoothDeviceId == btDevice.id &&
                ((usingMediaPlayer && btMediaPlayer != null) || (!usingMediaPlayer && btAudioTrack != null))
            ) {
                return
            }
        }

        stopBluetoothPlayer()

        if (usingMediaPlayer) {
            val uri = activeSoundUri ?: return
            try {
                val syncPos = synchronized(playerLock) {
                    try {
                        speakerMediaPlayer?.currentPosition ?: 0
                    } catch (_: Exception) {
                        0
                    }
                }
                val (player, enhancer) = createAlarmMediaPlayer(
                    context = appContext,
                    soundUri = uri,
                    preferredDevice = btDevice,
                    volume = currentVolume,
                    seekToPositionMs = syncPos
                )
                synchronized(playerLock) {
                    if (!isAlarmPlaying) {
                        releaseMediaPlayer(player, enhancer)
                        return
                    }
                    btMediaPlayer = player
                    btLoudnessEnhancer = enhancer
                    activeBluetoothDeviceId = btDevice.id
                }
                Log.d(TAG, "Started Bluetooth MediaPlayer on device type=${btDevice.type}, id=${btDevice.id}")
            } catch (e: Exception) {
                Log.w(TAG, "Bluetooth MediaPlayer failed; continuing on speaker only", e)
            }
        } else {
            try {
                val bufferSize = AudioTrack.getMinBufferSize(
                    SYNTH_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = createAlarmAudioTrack(
                    bufferSize = bufferSize,
                    preferredDevice = btDevice,
                    volume = currentVolume
                )
                synchronized(playerLock) {
                    if (!isAlarmPlaying) {
                        releaseAudioTrack(track)
                        return
                    }
                    btAudioTrack = track
                    activeBluetoothDeviceId = btDevice.id
                }
                Log.d(TAG, "Started Bluetooth AudioTrack on device type=${btDevice.type}, id=${btDevice.id}")
            } catch (e: Exception) {
                Log.w(TAG, "Bluetooth AudioTrack failed; continuing on speaker only", e)
            }
        }
    }

    private fun stopBluetoothPlayer() {
        val mediaToRelease: MediaPlayer?
        val enhancerToRelease: LoudnessEnhancer?
        val trackToRelease: AudioTrack?

        synchronized(playerLock) {
            mediaToRelease = btMediaPlayer
            enhancerToRelease = btLoudnessEnhancer
            trackToRelease = btAudioTrack
            btMediaPlayer = null
            btLoudnessEnhancer = null
            btAudioTrack = null
            activeBluetoothDeviceId = null
        }

        releaseMediaPlayer(mediaToRelease, enhancerToRelease)
        releaseAudioTrack(trackToRelease)
    }

    private fun releaseMediaPlayer(player: MediaPlayer?, enhancer: LoudnessEnhancer?) {
        try {
            enhancer?.enabled = false
            enhancer?.release()
        } catch (_: Exception) {}

        try {
            player?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {}
    }

    private fun releaseAudioTrack(track: AudioTrack?) {
        try {
            track?.let {
                if (it.state == AudioTrack.STATE_INITIALIZED) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: Exception) {}
    }

    private fun registerDeviceCallback(audioManager: AudioManager) {
        unregisterDeviceCallback()
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                if (!isAlarmPlaying) return
                val addedBt = addedDevices
                    .filter { isBluetoothOutputDevice(it) }
                    .minByOrNull { bluetoothPriority(it) }
                if (addedBt != null && !isBluetoothPlayerActive()) {
                    Log.d(TAG, "Bluetooth output connected while ringing (id=${addedBt.id})")
                    startBluetoothPlayer(addedBt)
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                if (!isAlarmPlaying) return
                val removedActiveId = activeBluetoothDeviceId
                if (removedActiveId != null && removedDevices.any { it.id == removedActiveId }) {
                    Log.d(TAG, "Active Bluetooth output disconnected while ringing (id=$removedActiveId)")
                    stopBluetoothPlayer()
                    val fallbackBt = findBluetoothOutputDevice(audioManager)
                    if (fallbackBt != null) {
                        startBluetoothPlayer(fallbackBt)
                    }
                }
            }
        }

        try {
            audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
            audioDeviceCallback = callback
            callbackAudioManager = audioManager
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register AudioDeviceCallback", e)
        }
    }

    private fun unregisterDeviceCallback() {
        val manager = callbackAudioManager
        val callback = audioDeviceCallback
        audioDeviceCallback = null
        callbackAudioManager = null
        if (manager != null && callback != null) {
            try {
                manager.unregisterAudioDeviceCallback(callback)
            } catch (_: Exception) {}
        }
    }

    private fun applyVolumeToActivePlayers(volume: Float) {
        currentVolume = volume
        _liveVolumeFlow.value = volume

        synchronized(playerLock) {
            try {
                speakerMediaPlayer?.setVolume(volume, volume)
            } catch (_: Exception) {}
            try {
                btMediaPlayer?.setVolume(volume, volume)
            } catch (_: Exception) {}
            try {
                speakerAudioTrack?.setVolume(volume)
            } catch (_: Exception) {}
            try {
                btAudioTrack?.setVolume(volume)
            } catch (_: Exception) {}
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

        val appContext = context.applicationContext
        activeAppContext = appContext
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        if (overrideSilentAndDnd) {
            enforceAudibleAlarmVolume(appContext)
        }

        val initialVol = if (gradualVolume) startVolume else maxVolume
        currentVolume = initialVol
        _liveVolumeFlow.value = initialVol

        val speakerDevice = audioManager?.let { findSpeakerDevice(it) }
        val bluetoothDevice = audioManager?.let { findBluetoothOutputDevice(it) }

        // Custom imported audio playback (speaker always plays even if Bluetooth fails)
        if (!soundUri.isNullOrBlank()) {
            try {
                val (spkPlayer, spkEnhancer) = createAlarmMediaPlayer(
                    context = appContext,
                    soundUri = soundUri,
                    preferredDevice = speakerDevice,
                    volume = initialVol
                )
                synchronized(playerLock) {
                    speakerMediaPlayer = spkPlayer
                    speakerLoudnessEnhancer = spkEnhancer
                    usingMediaPlayer = true
                    activeSoundUri = soundUri
                    isAlarmPlaying = true
                }

                // Start a second MediaPlayer for Bluetooth if connected
                if (bluetoothDevice != null) {
                    startBluetoothPlayer(bluetoothDevice)
                }

                if (audioManager != null) {
                    registerDeviceCallback(audioManager)
                }

                if (gradualVolume) {
                    VolumeManagementService.startGradualEscalation(
                        context = appContext,
                        scope = scope,
                        fadeDurationSeconds = gradualDurationSeconds,
                        startVolumeRatio = startVolume,
                        targetVolumeRatio = maxVolume
                    ) { vol ->
                        applyVolumeToActivePlayers(vol)
                    }
                } else {
                    applyVolumeToActivePlayers(maxVolume)
                }
                return
            } catch (e: Exception) {
                Log.e(TAG, "Error playing custom audio on speaker: $soundUri", e)
                stopAlarmSound()
                activeAppContext = appContext
                currentVolume = initialVol
                _liveVolumeFlow.value = initialVol
            }
        }

        // Synthesized tone generation (speaker always plays even if Bluetooth fails)
        val bufferSize = AudioTrack.getMinBufferSize(
            SYNTH_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val spkTrack = createAlarmAudioTrack(
            bufferSize = bufferSize,
            preferredDevice = speakerDevice,
            volume = initialVol
        )

        synchronized(playerLock) {
            speakerAudioTrack = spkTrack
            usingMediaPlayer = false
            activeSoundUri = null
            isAlarmPlaying = true
        }

        // Start a second AudioTrack for Bluetooth if connected
        if (bluetoothDevice != null) {
            startBluetoothPlayer(bluetoothDevice)
        }

        if (audioManager != null) {
            registerDeviceCallback(audioManager)
        }

        if (gradualVolume) {
            VolumeManagementService.startGradualEscalation(
                context = appContext,
                scope = scope,
                fadeDurationSeconds = gradualDurationSeconds,
                startVolumeRatio = startVolume,
                targetVolumeRatio = maxVolume
            ) { vol ->
                applyVolumeToActivePlayers(vol)
            }
        } else {
            applyVolumeToActivePlayers(maxVolume)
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

            while (isActive && isAlarmPlaying) {
                val freq = frequencies[((System.currentTimeMillis() / 400) % frequencies.size).toInt()]
                val phaseIncrement = 2.0 * Math.PI * freq / SYNTH_SAMPLE_RATE
                val vol = currentVolume

                for (i in shortBuffer.indices) {
                    val sample = sin(phase) * vol
                    shortBuffer[i] = (sample * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    phase += phaseIncrement
                    if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI
                }

                // Always write to the built-in speaker track first
                val spk = synchronized(playerLock) { speakerAudioTrack }
                try {
                    spk?.write(shortBuffer, 0, shortBuffer.size)
                } catch (e: Exception) {
                    Log.w(TAG, "Speaker AudioTrack write failed", e)
                }

                // Mirror to the Bluetooth track if connected; ignore failures so speaker never stops
                val bt = synchronized(playerLock) { btAudioTrack }
                if (bt != null) {
                    try {
                        bt.write(shortBuffer, 0, shortBuffer.size)
                    } catch (e: Exception) {
                        Log.w(TAG, "Bluetooth AudioTrack write failed; stopping BT track", e)
                        stopBluetoothPlayer()
                    }
                }
            }
        }
    }

    fun stopAlarmSound() {
        isAlarmPlaying = false
        unregisterDeviceCallback()

        playbackJob?.cancel()
        playbackJob = null
        VolumeManagementService.stop()

        val spkMedia: MediaPlayer?
        val spkEnhancer: LoudnessEnhancer?
        val btMedia: MediaPlayer?
        val btEnhancer: LoudnessEnhancer?
        val spkTrack: AudioTrack?
        val btTrack: AudioTrack?

        synchronized(playerLock) {
            spkMedia = speakerMediaPlayer
            spkEnhancer = speakerLoudnessEnhancer
            btMedia = btMediaPlayer
            btEnhancer = btLoudnessEnhancer
            spkTrack = speakerAudioTrack
            btTrack = btAudioTrack

            speakerMediaPlayer = null
            speakerLoudnessEnhancer = null
            btMediaPlayer = null
            btLoudnessEnhancer = null
            speakerAudioTrack = null
            btAudioTrack = null
            activeBluetoothDeviceId = null
            activeSoundUri = null
            usingMediaPlayer = false
        }

        releaseMediaPlayer(spkMedia, spkEnhancer)
        releaseMediaPlayer(btMedia, btEnhancer)
        releaseAudioTrack(spkTrack)
        releaseAudioTrack(btTrack)

        activeAppContext = null
        _liveVolumeFlow.value = 0f
    }

    fun playPreview(
        context: Context,
        scope: CoroutineScope,
        soundTitle: String,
        soundUri: String?,
        segment: Pair<Int, Int>? = soundUri?.let { CustomToneManager.getSegment(context, it) }
    ) {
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
                    if (segment != null) seekTo(segment.first.toLong(), MediaPlayer.SEEK_CLOSEST)
                    start()
                }
                previewPlayer = player
                previewJob = scope.launch {
                    delay(segment?.let { (it.second - it.first).toLong().coerceAtMost(30_000L) } ?: 7000L)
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
