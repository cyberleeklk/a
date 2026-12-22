package com.example.ui.liquid

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.hypot

/**
 * Renders a GPU-accelerated, touch-origin specular liquid ripple and moving internal reflection
 * directly over a glass surface. Never uses static GIFs or generic flat circle overlays.
 */
fun Modifier.liquidRippleOverlay(
    state: LiquidInteractionState,
    highlightColor: Color = Color.White,
    accentGlowColor: Color = Color.White,
): Modifier = this.drawWithContent {
    drawContent()

    val hAlpha = state.highlightAlpha.value
    val rAlpha = state.rippleAlpha.value
    val rProg = state.rippleProgress.value

    if (hAlpha <= 0.005f && rAlpha <= 0.005f) return@drawWithContent

    val origin = if (state.touchPoint != Offset.Unspecified) {
        state.touchPoint
    } else {
        Offset(size.width * 0.5f, size.height * 0.5f)
    }

    val maxRadius = hypot(size.width, size.height) * 0.92f

    // 1. Touch-position-aware specular spotlight
    if (hAlpha > 0.005f) {
        val spotRadius = maxRadius * 0.55f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    highlightColor.copy(alpha = 0.24f * hAlpha),
                    accentGlowColor.copy(alpha = 0.10f * hAlpha),
                    Color.Transparent,
                ),
                center = origin,
                radius = spotRadius,
            ),
            center = origin,
            radius = spotRadius,
        )
    }

    // 2. Expanding liquid wave ring from exact finger coordinate
    if (rAlpha > 0.005f) {
        val waveRadius = (18f + maxRadius * rProg).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.58f to accentGlowColor.copy(alpha = 0.06f * rAlpha),
                    0.82f to highlightColor.copy(alpha = 0.28f * rAlpha),
                    1.0f to Color.Transparent,
                ),
                center = origin,
                radius = waveRadius,
            ),
            center = origin,
            radius = waveRadius,
        )
    }
}
