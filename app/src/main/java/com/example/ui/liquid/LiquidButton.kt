package com.example.ui.liquid

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeBright
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextTertiary

enum class LiquidButtonVariant {
    PRIMARY,
    SECONDARY,
    CAPSULE,
    DESTRUCTIVE,
    FLOATING,
    GHOST,
}

enum class LiquidButtonStatus {
    IDLE,
    LOADING,
    SUCCESS,
    ERROR,
}

/**
 * Universal V7 LiquidButton — immediate touch-responsive compression, exact finger-origin
 * liquid specular ripple, adaptive border glow, dimension-preserving loading state,
 * duplicate-tap protection, haptic feedback, and reduced-motion compliance.
 */
@Composable
fun LiquidButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: LiquidButtonVariant = LiquidButtonVariant.PRIMARY,
    status: LiquidButtonStatus = LiquidButtonStatus.IDLE,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(24.dp),
    testTag: String? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val liquidState = rememberLiquidInteractionState(reducedMotion)
    val interactiveEnabled = enabled && status == LiquidButtonStatus.IDLE

    LaunchedEffect(status) {
        if (status == LiquidButtonStatus.ERROR) {
            liquidState.triggerErrorFeedback()
        }
    }

    val fillColors = when {
        !enabled && status == LiquidButtonStatus.IDLE -> listOf(
            Color(0x18FFFFFF),
            Color(0x0EFFFFFF),
        )
        status == LiquidButtonStatus.SUCCESS -> listOf(
            StatusSuccess.copy(alpha = 0.92f),
            Color(0xFF10B981).copy(alpha = 0.85f),
        )
        status == LiquidButtonStatus.ERROR -> listOf(
            StatusError.copy(alpha = 0.9f),
            Color(0xFFDC2626).copy(alpha = 0.82f),
        )
        variant == LiquidButtonVariant.PRIMARY -> listOf(
            EmberOrangeBright,
            EmberOrange,
        )
        variant == LiquidButtonVariant.DESTRUCTIVE -> listOf(
            StatusError.copy(alpha = 0.28f),
            StatusError.copy(alpha = 0.16f),
        )
        variant == LiquidButtonVariant.SECONDARY -> listOf(
            Color(0x36FFFFFF),
            Color(0x18FFFFFF),
        )
        variant == LiquidButtonVariant.FLOATING -> listOf(
            Color(0xD916161F),
            Color(0xC20E0E14),
        )
        variant == LiquidButtonVariant.CAPSULE -> listOf(
            Color(0x28FFFFFF),
            Color(0x14FFFFFF),
        )
        else -> listOf(Color(0x14FFFFFF), Color(0x0AFFFFFF))
    }

    val contentColor = when {
        !enabled && status == LiquidButtonStatus.IDLE -> TextTertiary
        status == LiquidButtonStatus.SUCCESS -> TextOnAccent
        status == LiquidButtonStatus.ERROR -> Color.White
        variant == LiquidButtonVariant.PRIMARY -> TextOnAccent
        variant == LiquidButtonVariant.DESTRUCTIVE -> StatusError
        else -> TextPrimary
    }

    val borderColor = when {
        status == LiquidButtonStatus.SUCCESS -> StatusSuccess
        status == LiquidButtonStatus.ERROR -> StatusError
        variant == LiquidButtonVariant.PRIMARY -> Color.White.copy(alpha = 0.42f)
        variant == LiquidButtonVariant.DESTRUCTIVE -> StatusError.copy(alpha = 0.52f)
        variant == LiquidButtonVariant.GHOST -> GlassBorderSubtle
        else -> GlassBorderLight
    }

    val glowColor = when (variant) {
        LiquidButtonVariant.PRIMARY -> Color(0xFFFFD8B5)
        LiquidButtonVariant.DESTRUCTIVE -> StatusError
        else -> EmberOrangeBright
    }

    val pressScale = when (variant) {
        LiquidButtonVariant.PRIMARY -> LiquidMotionTokens.PRESS_SCALE_PRIMARY
        LiquidButtonVariant.CAPSULE -> LiquidMotionTokens.PRESS_SCALE_CAPSULE
        else -> LiquidMotionTokens.PRESS_SCALE_SECONDARY
    }

    LiquidSurface(
        shape = shape,
        fillColors = fillColors,
        borderBaseColor = borderColor,
        interactionState = liquidState,
        elevation = when (variant) {
            LiquidButtonVariant.PRIMARY, LiquidButtonVariant.FLOATING -> 14.dp
            LiquidButtonVariant.GHOST -> 2.dp
            else -> 8.dp
        },
        pressedScale = pressScale,
        accentGlowColor = glowColor,
        modifier = modifier
            .heightIn(min = LiquidMotionTokens.MinTouchTarget)
            .liquidTouchTracker(liquidState, enabled = interactiveEnabled)
            .clickable(
                enabled = interactiveEnabled,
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
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .align(Alignment.Center),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = status,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.88f, animationSpec = LiquidMotionTokens.feedbackSpring())) togetherWith
                        (fadeOut(tween(110)) + scaleOut(targetScale = 0.92f, animationSpec = tween(110)))
                },
                label = "liquidButtonStatus",
            ) { currentStatus ->
                when (currentStatus) {
                    LiquidButtonStatus.LOADING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.4.dp,
                            color = contentColor,
                            trackColor = contentColor.copy(alpha = 0.2f),
                        )
                    }
                    LiquidButtonStatus.SUCCESS -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Success",
                                tint = contentColor,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = contentColor,
                                maxLines = 1,
                            )
                        }
                    }
                    LiquidButtonStatus.ERROR -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = contentColor,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = contentColor,
                                maxLines = 1,
                            )
                        }
                    }
                    LiquidButtonStatus.IDLE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (leadingIcon != null) {
                                Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
