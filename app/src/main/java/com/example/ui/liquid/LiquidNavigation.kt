package com.example.ui.liquid

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassNavDestination
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeBright
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TextSecondary

/**
 * Apple-inspired V7 floating Liquid Glass Navigation Capsule featuring a continuous
 * spring-physics sliding indicator pill, morphing icon scale, luminous top edge,
 * touch-origin liquid lighting, and haptic feedback.
 */
@Composable
fun LiquidNavigationBar(
    destinations: List<GlassNavDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (destinations.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidSurface(
            shape = RoundedCornerShape(34.dp),
            fillColors = listOf(Color(0xD812121A), Color(0xEC0A0A0F)),
            borderBaseColor = GlassBorderLight,
            elevation = 20.dp,
            pressedScale = 1f,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(68.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                val itemWidth = maxWidth / destinations.size
                val indicatorX by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = if (reducedMotion) LiquidMotionTokens.reducedTween(80)
                    else LiquidMotionTokens.navIndicatorSpring(),
                    label = "liquidNavIndicatorX",
                )

                // Continuous sliding liquid glass pill behind active destination
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    EmberOrangeBright.copy(alpha = 0.28f),
                                    EmberOrange.copy(alpha = 0.14f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    EmberOrange.copy(alpha = 0.42f),
                                ),
                            ),
                            shape = RoundedCornerShape(28.dp),
                        ),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val liquidState = rememberLiquidInteractionState(reducedMotion)
                        val tint by animateColorAsState(
                            targetValue = if (selected) EmberOrangeBright else TextSecondary,
                            animationSpec = LiquidMotionTokens.fastSpring(),
                            label = "navItemTint",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) 1.12f else 1f,
                            animationSpec = LiquidMotionTokens.feedbackSpring(),
                            label = "navItemScale",
                        )
                        val iconLift by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) -2f else 0f,
                            animationSpec = LiquidMotionTokens.navIndicatorSpring(),
                            label = "navItemLift",
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .liquidTouchTracker(liquidState, enabled = true)
                                .liquidRippleOverlay(liquidState, accentGlowColor = EmberOrangeBright)
                                .clickable(
                                    role = Role.Tab,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigate(dest.route)
                                    }
                                }
                                .testTag(dest.testTag),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                            translationY = iconLift
                                        },
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = tint,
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
}
