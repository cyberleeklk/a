package com.example.ui.liquid

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Fluid segmented capsule switcher with a continuously sliding spring-physics glass pill indicator.
 */
@Composable
fun LiquidCapsuleBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)

    LiquidSurface(
        shape = RoundedCornerShape(26.dp),
        fillColors = listOf(Color(0x1EFFFFFF), Color(0x0EFFFFFF)),
        borderBaseColor = GlassBorderSubtle,
        elevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(4.dp),
        ) {
            val segmentWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * safeIndex,
                animationSpec = if (reducedMotion) LiquidMotionTokens.reducedTween(80)
                else LiquidMotionTokens.navIndicatorSpring(),
                label = "capsuleSlideOffset",
            )

            // Sliding translucent ember capsule indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                EmberOrangeBright.copy(alpha = 0.34f),
                                EmberOrange.copy(alpha = 0.22f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.45f),
                                EmberOrange.copy(alpha = 0.4f),
                            ),
                        ),
                        shape = RoundedCornerShape(22.dp),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, title ->
                    val selected = index == safeIndex
                    val liquidState = rememberLiquidInteractionState(reducedMotion)
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) TextPrimary else TextSecondary,
                        animationSpec = LiquidMotionTokens.fastSpring(),
                        label = "capsuleTextColor",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .liquidTouchTracker(liquidState, enabled = true)
                            .liquidRippleOverlay(liquidState, accentGlowColor = EmberOrangeBright)
                            .clickable(
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive filter/tag capsule with liquid touch ripple, spring compression, and smooth active tinting.
 */
@Composable
fun LiquidFilterCapsule(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val liquidState = rememberLiquidInteractionState(reducedMotion)

    val bgTop by animateColorAsState(
        targetValue = if (selected) EmberOrangeBright.copy(alpha = 0.30f) else Color(0x1CFFFFFF),
        animationSpec = LiquidMotionTokens.fastSpring(),
        label = "chipBgTop",
    )
    val bgBottom by animateColorAsState(
        targetValue = if (selected) EmberOrange.copy(alpha = 0.18f) else GlassFillSubtle,
        animationSpec = LiquidMotionTokens.fastSpring(),
        label = "chipBgBottom",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) EmberOrange.copy(alpha = 0.72f) else GlassBorderSubtle,
        animationSpec = LiquidMotionTokens.fastSpring(),
        label = "chipBorder",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) EmberOrangeBright else TextSecondary,
        animationSpec = LiquidMotionTokens.fastSpring(),
        label = "chipText",
    )

    LiquidSurface(
        shape = RoundedCornerShape(22.dp),
        fillColors = listOf(bgTop, bgBottom),
        borderBaseColor = borderColor,
        interactionState = liquidState,
        elevation = if (selected) 6.dp else 2.dp,
        pressedScale = LiquidMotionTokens.PRESS_SCALE_CAPSULE,
        accentGlowColor = EmberOrangeBright,
        modifier = modifier
            .heightIn(min = LiquidMotionTokens.MinTouchTarget)
            .liquidTouchTracker(liquidState, enabled = true)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.Center),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
