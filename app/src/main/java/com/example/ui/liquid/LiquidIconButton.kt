package com.example.ui.liquid

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TextPrimary

/**
 * Floating circular/rounded Liquid Glass Icon Button with 48.dp guaranteed touch target,
 * reactive icon micro-scale, luminous specular highlight, and spring release physics.
 */
@Composable
fun LiquidIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    accentGlow: Color = EmberOrange,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    containerFill: List<Color> = listOf(Color(0xB8181822), Color(0xCC0E0E14)),
    borderColor: Color = GlassBorderLight,
    iconSize: Dp = 21.dp,
    testTag: String? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val liquidState = rememberLiquidInteractionState(reducedMotion)
    val press = liquidState.pressProgress.value
    val iconScale = (1f - 0.12f * press.coerceIn(0f, 1.2f)).coerceIn(0.84f, 1.05f)

    LiquidSurface(
        shape = shape,
        fillColors = containerFill,
        borderBaseColor = borderColor,
        interactionState = liquidState,
        elevation = 8.dp,
        pressedScale = LiquidMotionTokens.PRESS_SCALE_ICON,
        accentGlowColor = accentGlow,
        modifier = modifier
            .size(LiquidMotionTokens.MinTouchTarget)
            .liquidTouchTracker(liquidState, enabled = enabled)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
            )
        }
    }
}
