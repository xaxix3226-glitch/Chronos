package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Modern Bidirectional Swipe Wake Slider.
 * - Drag Right -> Dismiss Alarm
 * - Drag Left  -> Snooze Alarm
 * Includes spring physics, haptic feedback, and dynamic directional color glowing.
 */
@Composable
fun SwipeWakeSlider(
    modifier: Modifier = Modifier,
    canSnooze: Boolean = true,
    snoozeMinutes: Int = 10,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val offsetX = remember { Animatable(0f) }
    var triggered by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(Charcoal.copy(alpha = 0.85f))
            .border(1.5.dp, CharcoalBorder, RoundedCornerShape(36.dp))
            .testTag("swipe_wake_slider"),
        contentAlignment = Alignment.Center
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val thumbSizeDp = 60.dp
        val thumbSizePx = with(density) { thumbSizeDp.toPx() }
        val maxDragPx = (totalWidthPx - thumbSizePx) / 2f
        val threshold = maxDragPx * 0.72f

        val currentOffset = offsetX.value
        val normalizedOffset = (currentOffset / maxDragPx).coerceIn(-1f, 1f)

        // Dynamic background track gradient based on swipe direction
        val trackBrush = when {
            normalizedOffset > 0.1f -> {
                // Dragging right -> Amber / Green for Dismiss
                Brush.horizontalGradient(
                    colors = listOf(
                        Charcoal,
                        AmberPrimary.copy(alpha = 0.25f * normalizedOffset),
                        AmberGlow.copy(alpha = 0.5f * normalizedOffset)
                    )
                )
            }
            normalizedOffset < -0.1f && canSnooze -> {
                // Dragging left -> Cyan for Snooze
                val mag = abs(normalizedOffset)
                Brush.horizontalGradient(
                    colors = listOf(
                        CyanAccent.copy(alpha = 0.5f * mag),
                        CyanAccent.copy(alpha = 0.2f * mag),
                        Charcoal
                    )
                )
            }
            else -> {
                Brush.horizontalGradient(
                    colors = listOf(Charcoal, CharcoalLight.copy(alpha = 0.5f), Charcoal)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(trackBrush)
        )

        // Background hint texts on left and right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Snooze Hint
            if (canSnooze) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = null,
                        tint = if (normalizedOffset < -0.3f) CyanAccent else TextDisabled,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "SNOOZE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (normalizedOffset < -0.3f) CyanAccent else TextDisabled,
                        letterSpacing = 1.sp
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.width(60.dp)) // thumb area placeholder

            // Right Dismiss Hint
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "DISMISS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (normalizedOffset > 0.3f) AmberPrimary else TextDisabled,
                    letterSpacing = 1.sp
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = if (normalizedOffset > 0.3f) AmberPrimary else TextDisabled,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Draggable Circular Thumb
        val thumbColor by animateColorAsState(
            targetValue = when {
                normalizedOffset > 0.6f -> SuccessGreen
                normalizedOffset > 0.2f -> AmberPrimary
                normalizedOffset < -0.6f && canSnooze -> CyanAccent
                normalizedOffset < -0.2f && canSnooze -> CyanAccent.copy(alpha = 0.8f)
                else -> AmberPrimary
            },
            label = "thumb_color"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(thumbColor)
                .border(2.dp, DeepBlack.copy(alpha = 0.3f), CircleShape)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (triggered == 0f) {
                            val target = (offsetX.value + delta).coerceIn(
                                if (canSnooze) -maxDragPx else 0f,
                                maxDragPx
                            )
                            coroutineScope.launch {
                                offsetX.snapTo(target)
                            }
                        }
                    },
                    onDragStopped = {
                        val finalOffset = offsetX.value
                        if (finalOffset >= threshold) {
                            // Dismiss triggered
                            triggered = 1f
                            try {
                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            } catch (_: Exception) {}
                            onDismiss()
                        } else if (canSnooze && finalOffset <= -threshold) {
                            // Snooze triggered
                            triggered = -1f
                            try {
                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            } catch (_: Exception) {}
                            onSnooze()
                        } else {
                            // Spring back to center
                            coroutineScope.launch {
                                offsetX.animateTo(
                                    0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val icon = when {
                normalizedOffset > 0.3f -> Icons.Default.AlarmOn
                normalizedOffset < -0.3f && canSnooze -> Icons.Default.Snooze
                else -> Icons.Default.AlarmOn
            }
            Icon(
                imageVector = icon,
                contentDescription = "Swipe to Snooze or Dismiss",
                tint = DeepBlack,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
