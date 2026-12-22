package com.example.ui.liquid

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.AuthProviderType
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Tactile liquid provider authentication button with spring compression,
 * finger-origin specular highlight, haptic click, and clean custom brand marks.
 */
@Composable
fun LiquidProviderButton(
    provider: AuthProviderType,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    configured: Boolean = true,
    testTag: String? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val liquidState = rememberLiquidInteractionState(reducedMotion)
    val interactive = enabled && !isLoading

    val fillColors = when (provider) {
        AuthProviderType.GOOGLE -> listOf(Color(0x22FFFFFF), Color(0x12FFFFFF))
        AuthProviderType.FACEBOOK -> listOf(Color(0x281877F2), Color(0x181877F2))
        AuthProviderType.DEATH_LEGION -> listOf(Color(0x24FF6B2B), Color(0x12FF6B2B))
        AuthProviderType.EMAIL -> listOf(Color(0x20FFFFFF), Color(0x10FFFFFF))
    }

    val borderColor = when (provider) {
        AuthProviderType.FACEBOOK -> Color(0x551877F2)
        AuthProviderType.DEATH_LEGION -> EmberOrange.copy(alpha = 0.45f)
        else -> GlassBorderSubtle
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .liquidTouchTracker(liquidState, enabled = interactive)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
    ) {
        LiquidSurface(
            shape = RoundedCornerShape(18.dp),
            fillColors = fillColors,
            borderBaseColor = borderColor,
            interactionState = liquidState,
            accentGlowColor = if (configured) Color.White else Color.White.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = TextPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    ProviderBrandMark(provider = provider, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (configured) TextPrimary else TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ProviderBrandMark(provider: AuthProviderType, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (provider) {
            AuthProviderType.GOOGLE -> {
                val stroke = Stroke(width = w * 0.19f, cap = StrokeCap.Butt)
                val inset = w * 0.12f
                val arcSize = Size(w - inset * 2, h - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(Color(0xFF4285F4), -15f, 95f, false, topLeft, arcSize, style = stroke)
                drawArc(Color(0xFF34A853), 80f, 95f, false, topLeft, arcSize, style = stroke)
                drawArc(Color(0xFFFBBC05), 175f, 65f, false, topLeft, arcSize, style = stroke)
                drawArc(Color(0xFFEA4335), 240f, 80f, false, topLeft, arcSize, style = stroke)
                drawLine(
                    color = Color(0xFF4285F4),
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.89f, h * 0.50f),
                    strokeWidth = w * 0.19f,
                    cap = StrokeCap.Butt,
                )
            }
            AuthProviderType.FACEBOOK -> {
                drawCircle(color = Color(0xFF1877F2), radius = w * 0.48f)
                val path = Path().apply {
                    moveTo(w * 0.58f, h * 0.86f)
                    lineTo(w * 0.58f, h * 0.55f)
                    lineTo(w * 0.69f, h * 0.55f)
                    lineTo(w * 0.72f, h * 0.42f)
                    lineTo(w * 0.58f, h * 0.42f)
                    lineTo(w * 0.58f, h * 0.34f)
                    quadraticTo(w * 0.58f, h * 0.27f, w * 0.66f, h * 0.27f)
                    lineTo(w * 0.73f, h * 0.27f)
                    lineTo(w * 0.73f, h * 0.15f)
                    lineTo(w * 0.62f, h * 0.15f)
                    quadraticTo(w * 0.44f, h * 0.15f, w * 0.44f, h * 0.34f)
                    lineTo(w * 0.44f, h * 0.42f)
                    lineTo(w * 0.34f, h * 0.42f)
                    lineTo(w * 0.34f, h * 0.55f)
                    lineTo(w * 0.44f, h * 0.55f)
                    lineTo(w * 0.44f, h * 0.86f)
                    close()
                }
                drawPath(path, Color.White)
            }
            AuthProviderType.DEATH_LEGION -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.88f, h * 0.24f)
                    lineTo(w * 0.82f, h * 0.64f)
                    lineTo(w * 0.50f, h * 0.92f)
                    lineTo(w * 0.18f, h * 0.64f)
                    lineTo(w * 0.12f, h * 0.24f)
                    close()
                }
                drawPath(shield, EmberOrange.copy(alpha = 0.24f))
                drawPath(shield, EmberOrange, style = Stroke(width = w * 0.09f))
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.50f, h * 0.28f),
                    end = Offset(w * 0.50f, h * 0.70f),
                    strokeWidth = w * 0.10f,
                    cap = StrokeCap.Round,
                )
            }
            AuthProviderType.EMAIL -> {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.8f),
                    topLeft = Offset(w * 0.12f, h * 0.24f),
                    size = Size(w * 0.76f, h * 0.52f),
                    style = Stroke(width = w * 0.08f),
                )
            }
        }
    }
}
