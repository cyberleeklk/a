package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.liquid.LiquidButton
import com.example.ui.liquid.LiquidButtonVariant
import com.example.ui.liquid.LiquidCapsuleBar
import com.example.ui.liquid.LiquidFilterCapsule
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.liquid.LiquidMotionTokens
import com.example.ui.liquid.LiquidNavigationBar
import com.example.ui.liquid.LiquidSurface
import com.example.ui.liquid.liquidTouchTracker
import com.example.ui.liquid.rememberLiquidInteractionState
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassFillActive
import com.example.ui.theme.GlassFillDark
import com.example.ui.theme.GlassFillHeavy
import com.example.ui.theme.GlassFillMedium
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.GlassHighlightBottom
import com.example.ui.theme.GlassHighlightTop
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

enum class GlassTone { SUBTLE, FROSTED, DARK, ACCENT }

/**
 * 1. GlassSurface — Core Apple-inspired Liquid Glass layered container with
 * specular edge gradient, subtle top inner reflection, and accessible contrast.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tone: GlassTone = GlassTone.DARK,
    elevation: Dp = 8.dp,
    borderColor: Color = when (tone) {
        GlassTone.ACCENT -> EmberOrange.copy(alpha = 0.55f)
        GlassTone.FROSTED -> GlassBorderLight
        GlassTone.DARK -> GlassBorderSubtle
        GlassTone.SUBTLE -> GlassBorderSubtle.copy(alpha = 0.14f)
    },
    content: @Composable BoxScope.() -> Unit,
) {
    val fillBrush = when (tone) {
        GlassTone.SUBTLE -> Brush.verticalGradient(
            colors = listOf(GlassFillMedium, GlassFillSubtle),
        )
        GlassTone.FROSTED -> Brush.verticalGradient(
            colors = listOf(Color(0x36FFFFFF), Color(0x14FFFFFF)),
        )
        GlassTone.DARK -> Brush.verticalGradient(
            colors = listOf(GlassFillDark, GlassFillHeavy),
        )
        GlassTone.ACCENT -> Brush.linearGradient(
            colors = listOf(GlassFillActive, EmberGlow),
        )
    }

    val specularRim = Brush.linearGradient(
        colors = listOf(
            if (tone == GlassTone.ACCENT) EmberOrange.copy(alpha = 0.65f) else GlassHighlightTop,
            borderColor,
            GlassHighlightBottom,
        ),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = specularRim, shape = shape)
            .drawBehind {
                // Soft inner top highlight reflection
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.35f,
                    ),
                )
            },
        content = content,
    )
}

/**
 * Helper modifier for graceful native RenderEffect backdrop blur on Android 12+ backgrounds only.
 */
fun Modifier.optionalBackdropBlur(radius: Dp = 20.dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }

/**
 * 2. GlassCard — Interactive or static Liquid Glass content card.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tone: GlassTone = GlassTone.DARK,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    if (onClick != null) {
        val haptic = LocalHapticFeedback.current
        val liquidState = rememberLiquidInteractionState(reducedMotion)
        val fillColors = when (tone) {
            GlassTone.SUBTLE -> listOf(GlassFillMedium, GlassFillSubtle)
            GlassTone.FROSTED -> listOf(Color(0x36FFFFFF), Color(0x14FFFFFF))
            GlassTone.DARK -> listOf(GlassFillDark, GlassFillHeavy)
            GlassTone.ACCENT -> listOf(GlassFillActive, EmberGlow)
        }
        val borderColor = when (tone) {
            GlassTone.ACCENT -> EmberOrange.copy(alpha = 0.55f)
            GlassTone.FROSTED -> GlassBorderLight
            GlassTone.DARK -> GlassBorderSubtle
            GlassTone.SUBTLE -> GlassBorderSubtle.copy(alpha = 0.14f)
        }
        LiquidSurface(
            shape = shape,
            fillColors = fillColors,
            borderBaseColor = borderColor,
            interactionState = liquidState,
            elevation = if (tone == GlassTone.SUBTLE) 2.dp else 10.dp,
            pressedScale = LiquidMotionTokens.PRESS_SCALE_CARD,
            accentGlowColor = if (tone == GlassTone.ACCENT) EmberOrange else Color.White,
            modifier = modifier
                .liquidTouchTracker(liquidState, enabled = true)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                ),
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        GlassSurface(
            modifier = modifier,
            shape = shape,
            tone = tone,
            elevation = if (tone == GlassTone.SUBTLE) 2.dp else 10.dp,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

data class GlassNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

/**
 * 3. GlassNavigationBar — Floating translucent bottom capsule with spring active indicator.
 */
@Composable
fun GlassNavigationBar(
    destinations: List<GlassNavDestination>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidNavigationBar(
        destinations = destinations,
        currentRoute = currentRoute,
        onNavigate = onNavigate,
        modifier = modifier,
    )
}

/**
 * 4. GlassTabBar — Segmented frosted pill switcher with continuous sliding liquid capsule.
 */
@Composable
fun GlassTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidCapsuleBar(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
    )
}

enum class GlassButtonStyle { PRIMARY, SECONDARY, SUBTLE }

/**
 * 5. GlassButton — Accessible (48.dp min height) Liquid Glass action button backed by V7 LiquidButton.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    style: GlassButtonStyle = GlassButtonStyle.PRIMARY,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val variant = when (style) {
        GlassButtonStyle.PRIMARY -> LiquidButtonVariant.PRIMARY
        GlassButtonStyle.SECONDARY -> LiquidButtonVariant.SECONDARY
        GlassButtonStyle.SUBTLE -> LiquidButtonVariant.GHOST
    }
    LiquidButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        variant = variant,
        leadingIcon = leadingIcon,
        enabled = enabled,
        testTag = testTag,
    )
}

/**
 * 6. GlassSearchBar — Translucent search input with instant clear affordance.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        tone = GlassTone.DARK,
        elevation = 6.dp,
        borderColor = GlassBorderLight,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = if (query.isNotEmpty()) EmberOrange else TextSecondary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(EmberOrange),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("glass_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                LiquidIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    onClick = { onQueryChange("") },
                    tint = TextSecondary,
                    containerFill = listOf(Color(0x1EFFFFFF), Color(0x0EFFFFFF)),
                    borderColor = GlassBorderSubtle,
                    iconSize = 18.dp,
                    testTag = "glass_search_clear",
                )
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
        }
    }
}

/**
 * 7. GlassBottomSheet — Translucent modal bottom sheet with dark obsidian glass styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF0111116),
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                LiquidIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    onClick = onDismiss,
                    tint = TextSecondary,
                    containerFill = listOf(Color(0x28FFFFFF), Color(0x12FFFFFF)),
                    borderColor = GlassBorderSubtle,
                    iconSize = 20.dp,
                    testTag = "glass_sheet_close",
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

/**
 * 8. GlassModal — Centered Liquid Glass dialog panel.
 */
@Composable
fun GlassModal(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val appearProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            appearProgress.animateTo(
                targetValue = 1f,
                animationSpec = LiquidMotionTokens.modalSpring(),
            )
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassSurface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = appearProgress.value
                        val s = 0.92f + 0.08f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 28f
                    },
                shape = RoundedCornerShape(28.dp),
                tone = GlassTone.DARK,
                elevation = 24.dp,
                borderColor = GlassBorderLight,
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Dismiss dialog",
                            onClick = onDismiss,
                            tint = TextSecondary,
                            containerFill = listOf(Color(0x28FFFFFF), Color(0x12FFFFFF)),
                            borderColor = GlassBorderSubtle,
                            iconSize = 19.dp,
                            testTag = "glass_modal_close",
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                }
            }
        }
    }
}

/**
 * 9. GlassPlayerControls — Floating translucent glass control container for Media3 player overlay.
 */
@Composable
fun GlassPlayerControls(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable RowScope.() -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        tone = GlassTone.DARK,
        elevation = 12.dp,
        borderColor = GlassBorderLight,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

/**
 * 10. GlassFloatingPanel — Elevated contextual glass surface for floating hero actions or headers.
 */
@Composable
fun GlassFloatingPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        tone = GlassTone.DARK,
        elevation = 16.dp,
        borderColor = GlassBorderLight,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

enum class GlassNotificationType { INFO, SUCCESS, ERROR }

/**
 * 11. GlassNotification — Floating translucent toast banner.
 */
@Composable
fun GlassNotification(
    message: String?,
    type: GlassNotificationType = GlassNotificationType.INFO,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        val accent = when (type) {
            GlassNotificationType.SUCCESS -> StatusSuccess
            GlassNotificationType.ERROR -> StatusError
            GlassNotificationType.INFO -> StatusInfo
        }
        val icon = when (type) {
            GlassNotificationType.SUCCESS -> Icons.Rounded.CheckCircle
            GlassNotificationType.ERROR -> Icons.Rounded.ErrorOutline
            GlassNotificationType.INFO -> Icons.Rounded.Info
        }

        GlassSurface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 500.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            tone = GlassTone.DARK,
            borderColor = accent.copy(alpha = 0.55f),
            elevation = 16.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                LiquidIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Dismiss notification",
                    onClick = onDismiss,
                    tint = TextSecondary,
                    containerFill = listOf(Color(0x1CFFFFFF), Color(0x0EFFFFFF)),
                    borderColor = GlassBorderSubtle,
                    iconSize = 16.dp,
                    testTag = "glass_toast_dismiss",
                )
            }
        }
    }
}

/**
 * 12. GlassMenu — Styled dropdown menu matching the Liquid Glass obsidian palette.
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    items: List<Pair<String, () -> Unit>>,
    selectedLabel: String? = null,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = Color(0xF214141B),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GlassBorderLight),
    ) {
        items.forEach { (label, action) ->
            val isSelected = label == selectedLabel
            DropdownMenuItem(
                text = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) EmberOrange else TextPrimary,
                    )
                },
                onClick = {
                    action()
                    onDismiss()
                },
            )
        }
    }
}

@Composable
fun GlassPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidFilterCapsule(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    )
}
