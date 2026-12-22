package com.example.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * Centralized Apple-inspired spring & physics motion system for Death Anime.
 * Every transition respects [LocalReducedMotion] so motion stays comfortable and accessible.
 */
object MotionSystem {
    val LiquidEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val CrispEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // Spring specifications
    fun <T> fluidSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> sheetSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 380f,
    )

    val offsetSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun panelEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(120))
        } else {
            fadeIn(tween(260, easing = LiquidEase)) +
                scaleIn(
                    initialScale = 0.96f,
                    animationSpec = fluidSpring(),
                ) +
                slideInVertically(
                    initialOffsetY = { it / 16 },
                    animationSpec = offsetSpring,
                )
        }

    fun panelExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(100))
        } else {
            fadeOut(tween(180, easing = CrispEase)) +
                scaleOut(targetScale = 0.97f, animationSpec = tween(180))
        }

    fun authMorphTransform(
        forward: Boolean,
        reducedMotion: Boolean,
    ): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(120)) togetherWith fadeOut(tween(90))
        }
        val enterOffset = if (forward) 1 else -1
        return (fadeIn(tween(300, easing = LiquidEase)) +
            slideInHorizontally(
                initialOffsetX = { (it * 0.14f * enterOffset).toInt() },
                animationSpec = offsetSpring,
            ) +
            scaleIn(initialScale = 0.97f, animationSpec = fluidSpring())) togetherWith
            (fadeOut(tween(180, easing = CrispEase)) +
                slideOutHorizontally(
                    targetOffsetX = { (-it * 0.10f * enterOffset).toInt() },
                    animationSpec = offsetSpring,
                ) +
                scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
    }

    fun tabEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) fadeIn(tween(100))
        else fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.985f, animationSpec = fluidSpring())

    fun tabExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) fadeOut(tween(80))
        else fadeOut(tween(160, easing = CrispEase))

    fun AnimatedContentTransitionScope<*>.navSlideEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) fadeIn(tween(100))
        else slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = offsetSpring,
            initialOffset = { it / 5 },
        ) + fadeIn(tween(240, easing = LiquidEase))

    fun AnimatedContentTransitionScope<*>.navSlideExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) fadeOut(tween(80))
        else slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = offsetSpring,
            targetOffset = { it / 8 },
        ) + fadeOut(tween(180))

    fun AnimatedContentTransitionScope<*>.navPopEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) fadeIn(tween(100))
        else slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = offsetSpring,
            initialOffset = { it / 8 },
        ) + fadeIn(tween(220, easing = LiquidEase))

    fun AnimatedContentTransitionScope<*>.navPopExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) fadeOut(tween(80))
        else slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = offsetSpring,
            targetOffset = { it / 5 },
        ) + fadeOut(tween(180))

    fun messageAppearEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) fadeIn(tween(80))
        else fadeIn(tween(200, easing = LiquidEase)) +
            slideInVertically(initialOffsetY = { it / 3 }, animationSpec = snappySpring()) +
            scaleIn(initialScale = 0.94f, animationSpec = snappySpring())
}

/**
 * Adds tactile Apple-style press compression to interactive glass cards & buttons.
 */
@Composable
fun Modifier.glassPressEffect(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    val reducedMotion = LocalReducedMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = MotionSystem.snappySpring(),
        label = "glassPressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Subtle vertical parallax offset for hero backdrops.
 */
fun Modifier.heroParallax(scrollOffsetPx: Int, factor: Float = 0.25f): Modifier =
    this.graphicsLayer {
        translationY = scrollOffsetPx * factor
    }
