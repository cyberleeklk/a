package com.example.ui.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Explicit V7 interactive state for any liquid glass control.
 */
enum class LiquidInteractionPhase {
    IDLE,
    PRESSED,
    HELD,
    RELEASED,
    DISABLED,
    LOADING,
    SUCCESS,
    ERROR,
}

/**
 * Holds real pointer-connected state for a liquid glass control:
 * exact touch coordinates, ripple wave progression, highlight intensity,
 * hold detection, and smooth spring recovery on release or cancellation.
 */
@Stable
class LiquidInteractionState(
    private val scope: CoroutineScope,
    private val reducedMotion: Boolean,
) {
    var phase by mutableStateOf(LiquidInteractionPhase.IDLE)
        private set

    var isPressed by mutableStateOf(false)
        private set

    var isHeld by mutableStateOf(false)
        private set

    var touchPoint by mutableStateOf(Offset.Unspecified)
        private set

    var rippleTrigger by mutableIntStateOf(0)
        private set

    val pressProgress = Animatable(0f)
    val rippleProgress = Animatable(0f)
    val rippleAlpha = Animatable(0f)
    val highlightAlpha = Animatable(0f)
    val errorShakeX = Animatable(0f)

    private var holdJob: Job? = null
    private var rippleJob: Job? = null

    fun onDown(position: Offset) {
        touchPoint = position
        isPressed = true
        isHeld = false
        phase = LiquidInteractionPhase.PRESSED
        rippleTrigger++

        scope.launch {
            pressProgress.animateTo(
                targetValue = 1f,
                animationSpec = if (reducedMotion) LiquidMotionTokens.reducedTween(60)
                else LiquidMotionTokens.pressSpring(),
            )
        }
        scope.launch {
            highlightAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = if (reducedMotion) 60 else 90),
            )
        }
        startRipple()

        holdJob?.cancel()
        holdJob = scope.launch {
            delay(280L)
            if (isPressed) {
                isHeld = true
                phase = LiquidInteractionPhase.HELD
                if (!reducedMotion) {
                    pressProgress.animateTo(1.18f, LiquidMotionTokens.normalSpring())
                }
            }
        }
    }

    fun onMove(position: Offset) {
        touchPoint = position
    }

    fun onUp() {
        holdJob?.cancel()
        isPressed = false
        isHeld = false
        phase = LiquidInteractionPhase.RELEASED
        recoverSurface()
    }

    fun onCancel() {
        holdJob?.cancel()
        isPressed = false
        isHeld = false
        phase = LiquidInteractionPhase.IDLE
        recoverSurface()
    }

    fun triggerErrorFeedback() {
        if (reducedMotion) return
        scope.launch {
            val offsets = listOf(-10f, 10f, -7f, 7f, -3f, 0f)
            offsets.forEach { target ->
                errorShakeX.animateTo(target, tween(42))
            }
        }
    }

    private fun startRipple() {
        rippleJob?.cancel()
        rippleJob = scope.launch {
            if (reducedMotion) {
                rippleProgress.snapTo(1f)
                rippleAlpha.snapTo(0.28f)
                rippleAlpha.animateTo(0f, tween(140))
                return@launch
            }
            rippleProgress.snapTo(0f)
            rippleAlpha.snapTo(0.55f)
            launch {
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = LiquidMotionTokens.RIPPLE_DURATION_MS,
                        easing = LiquidMotionTokens.AppleFluidEase,
                    ),
                )
            }
            rippleAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = LiquidMotionTokens.RIPPLE_DURATION_MS,
                    easing = LiquidMotionTokens.AppleDecelEase,
                ),
            )
        }
    }

    private fun recoverSurface() {
        scope.launch {
            pressProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) LiquidMotionTokens.reducedTween(80)
                else LiquidMotionTokens.releaseSpring(),
            )
            if (!isPressed && phase == LiquidInteractionPhase.RELEASED) {
                phase = LiquidInteractionPhase.IDLE
            }
        }
        scope.launch {
            highlightAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = LiquidMotionTokens.HIGHLIGHT_FADE_MS),
            )
        }
    }
}

@Composable
fun rememberLiquidInteractionState(reducedMotion: Boolean): LiquidInteractionState {
    val scope = rememberCoroutineScope()
    return remember(scope, reducedMotion) {
        LiquidInteractionState(scope = scope, reducedMotion = reducedMotion)
    }
}

/**
 * Passive pointer observer that feeds exact touch coordinates into [LiquidInteractionState]
 * without blocking or competing with Compose's click/scroll gesture pipeline.
 */
fun Modifier.liquidTouchTracker(
    state: LiquidInteractionState,
    enabled: Boolean,
): Modifier = if (!enabled) {
    this
} else {
    this.pointerInput(state, enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            state.onDown(down.position)
            val up = waitForUpOrCancellation()
            if (up != null) {
                state.onMove(up.position)
                state.onUp()
            } else {
                state.onCancel()
            }
        }
    }
}
