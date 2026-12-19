package com.example.alarm

import android.content.Context
import com.example.data.model.Alarm

data class FloatingBubbleTheme(
    val name: String,
    val primaryColorHex: String
) {
    companion object {
        val PRESETS = listOf(
            FloatingBubbleTheme("Obsidian Amber", "#FFB300"),
            FloatingBubbleTheme("Cyber Cyan", "#00B0FF"),
            FloatingBubbleTheme("Emerald Minimal", "#4CAF50")
        )
    }
}

object FloatingPopUpManager {
    fun showFloatingAlarm(
        context: Context,
        alarm: Alarm,
        theme: FloatingBubbleTheme,
        onSnooze: () -> Unit,
        onDismiss: () -> Unit,
        onExpand: () -> Unit
    ) {
        // Overlay banner if permission granted, otherwise foreground heads-up notification handles it
    }

    fun dismissFloatingAlarm() {
    }
}
