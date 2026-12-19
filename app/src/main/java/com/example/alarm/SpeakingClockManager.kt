package com.example.alarm

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Calendar
import java.util.Locale

object SpeakingClockManager {
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                isInitialized = true
            }
        }
    }

    fun speakCurrentTime(context: Context) {
        if (!isInitialized || tts == null) {
            init(context)
        }
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR)
        val displayH = if (hour == 0) 12 else hour
        val minute = cal.get(Calendar.MINUTE)
        val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

        val timeString = if (minute == 0) {
            "It is $displayH o'clock $amPm"
        } else {
            String.format(Locale.getDefault(), "It is %d:%02d %s", displayH, minute, amPm)
        }

        tts?.speak(timeString, TextToSpeech.QUEUE_FLUSH, null, "CHRONOS_TIME")
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        isInitialized = false
    }
}
