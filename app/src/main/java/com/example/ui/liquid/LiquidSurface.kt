package com.example.ui.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Interactive Liquid Glass surface with depth shadow, adaptive inner top reflection,
 * luminous specular rim that brightens dynamically on touch, and optional press deformation.
 */
@Composable
fun LiquidSurface(
    shape: Shape,
    fillColors: List<Color>,
    borderBaseColor: Color,
    modifier: Modifier = Modifier,
    interactionState: LiquidInteractionState? = null,
    elevation: Dp = 10.dp,
    pressedScale: Float = LiquidMotionTokens.PRESS_SCALE_PRIMARY,
    accentGlowColor: Color = Color.White,
    content: @Composable BoxScope.() -> Unit,
) {
    val press = interactionState?.pressProgress?.value ?: 0f
    val clampedScale = (1f - (1f - pressedScale) * press).coerceIn(0.86f, 1.06f)
    val shakeX = interactionState?.errorShakeX?.value ?: 0f
    val liftAlpha = (0.09f + 0.10f * press.coerceIn(0f, 1f))
    val rimBoost = (0.45f + 0.45f * press.coerceIn(0f, 1f)).coerceIn(0f, 1f)

    val dynamicElevation = (elevation.value * (1f - 0.35f * press.coerceIn(0f, 1f))).dp

    val specularRim = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = rimBoost * 0.72f),
            borderBaseColor.copy(alpha = (borderBaseColor.alpha + 0.25f * press.coerceIn(0f, 1f)).coerceIn(0f, 1f)),
            Color.White.copy(alpha = 0.08f + 0.12f * press.coerceIn(0f, 1f)),
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = clampedScale
                scaleY = clampedScale
                translationX = shakeX
            }
            .shadow(
                elevation = dynamicElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(fillColors))
            .border(width = 1.dp, brush = specularRim, shape = shape)
            .drawBehind {
                // Soft curved internal top reflection
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = liftAlpha),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f,
                    ),
                )
            }
            .then(
                if (interactionState != null) {
                    Modifier.liquidRippleOverlay(
                        state = interactionState,
                        highlightColor = Color.White,
                        accentGlowColor = accentGlowColor,
                    )
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}
