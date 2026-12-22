package com.example.ui.liquid

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Animated Play ↔ Pause morphing icon for Video Player & Hero actions.
 */
@Composable
fun LiquidPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color = TextPrimary,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(80)) togetherWith fadeOut(tween(80))
            } else {
                (fadeIn(tween(140)) + scaleIn(initialScale = 0.6f, animationSpec = LiquidMotionTokens.feedbackSpring())) togetherWith
                    (fadeOut(tween(100)) + scaleOut(targetScale = 0.6f, animationSpec = tween(100)))
            }
        },
        label = "liquidPlayPause",
        modifier = modifier,
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

/**
 * Animated Heart/Favorite morphing icon with spring pop on activation.
 */
@Composable
fun LiquidHeartIcon(
    favorited: Boolean,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val tint by animateColorAsState(
        targetValue = if (favorited) EmberOrange else TextSecondary,
        animationSpec = LiquidMotionTokens.fastSpring(),
        label = "heartTint",
    )
    val scale by animateFloatAsState(
        targetValue = if (favorited && !reducedMotion) 1.18f else 1f,
        animationSpec = LiquidMotionTokens.feedbackSpring(),
        label = "heartScale",
    )
    Icon(
        imageVector = if (favorited) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = if (favorited) "Remove favorite" else "Add favorite",
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    )
}

/**
 * Animated Download ↔ Completed morphing icon.
 */
@Composable
fun LiquidDownloadIcon(
    completed: Boolean,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = completed,
        transitionSpec = {
            if (reducedMotion) fadeIn(tween(80)) togetherWith fadeOut(tween(80))
            else (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f, animationSpec = LiquidMotionTokens.feedbackSpring())) togetherWith
                fadeOut(tween(100))
        },
        label = "liquidDownload",
        modifier = modifier,
    ) { done ->
        Icon(
            imageVector = if (done) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
            contentDescription = if (done) "Downloaded" else "Download",
            tint = if (done) StatusSuccess else TextPrimary,
            modifier = Modifier.size(size),
        )
    }
}

/**
 * Animated confirmation checkmark icon.
 */
@Composable
fun LiquidCheckIcon(
    tint: Color = StatusSuccess,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = "Confirmed",
        tint = tint,
        modifier = modifier.size(size),
    )
}
