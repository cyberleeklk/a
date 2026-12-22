package com.example.ui.liquid

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for DEATH ANIME V7 Liquid Motion physics, durations, and surface tokens.
 * Never scatter unrelated spring/duration magic numbers across screens.
 */
object LiquidMotionTokens {
    // Curves
    val AppleFluidEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val AppleDecelEase = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    val AppleExitEase = CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)

    // Press & deformation constants
    const val PRESS_SCALE_PRIMARY = 0.945f
    const val PRESS_SCALE_SECONDARY = 0.958f
    const val PRESS_SCALE_ICON = 0.89f
    const val PRESS_SCALE_CARD = 0.972f
    const val PRESS_SCALE_CAPSULE = 0.935f
    const val PRESS_SCALE_HELD = 0.925f
    const val SUCCESS_PULSE_SCALE = 1.035f

    const val RIPPLE_DURATION_MS = 520
    const val HIGHLIGHT_FADE_MS = 240
    const val FAST_MS = 140
    const val NORMAL_MS = 240
    const val EXPANSION_MS = 320
    const val SHEET_MS = 300
    const val MODAL_MS = 260
    const val IMAGE_MS = 360

    val MinTouchTarget: Dp = 48.dp
    val SubtleCornerShift: Dp = 3.dp

    // Reusable spring specifications
    fun <T> fastSpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessHigh,
    )

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = 620f,
    )

    fun <T> releaseSpring() = spring<T>(
        dampingRatio = 0.58f,
        stiffness = 380f,
    )

    fun <T> normalSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> surfaceExpansionSpring() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = 340f,
    )

    fun <T> navIndicatorSpring() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 410f,
    )

    fun <T> sheetSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 360f,
    )

    fun <T> modalSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 400f,
    )

    fun <T> feedbackSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 420f,
    )

    val intOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = 380f,
    )

    fun <T> reducedTween(durationMs: Int = 90) = tween<T>(durationMillis = durationMs)
}
