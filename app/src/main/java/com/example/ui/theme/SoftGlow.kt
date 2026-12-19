package com.example.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a subtle, soft radial glow behind the target composable.
 * Used sparingly — only on the ringing clock time, loading screen icon,
 * and timer keypad Start button.
 */
fun Modifier.softGlow(
    color: Color,
    radius: Dp = 140.dp,
    alpha: Float = 0.24f
): Modifier = this.drawBehind {
    val radiusPx = radius.toPx().coerceAtLeast(1f)
    val safeAlpha = alpha.coerceIn(0f, 1f)
    if (safeAlpha > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to color.copy(alpha = safeAlpha),
                0.4f to color.copy(alpha = safeAlpha * 0.45f),
                0.75f to color.copy(alpha = safeAlpha * 0.14f),
                1.0f to Color.Transparent,
                center = center,
                radius = radiusPx
            ),
            radius = radiusPx,
            center = center
        )
    }
}
