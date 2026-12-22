package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.PasswordStrength
import com.example.ui.liquid.LiquidButton
import com.example.ui.liquid.LiquidButtonStatus
import com.example.ui.liquid.LiquidButtonVariant
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeBright
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MotionSystem
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.cos
import kotlin.math.sin

/**
 * Continuous atmospheric Liquid Glass backdrop with slow ambient ember orbs
 * layered over the cinematic obsidian artwork.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "liquidBg")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbDrift",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_backdrop_1797842990224),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.42f,
            modifier = Modifier.fillMaxSize(),
        )

        // Ambient liquid light orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val phase = if (reducedMotion) 0f else drift
            val emberCenter = Offset(
                x = size.width * (0.28f + 0.14f * cos(phase)),
                y = size.height * (0.22f + 0.08f * sin(phase)),
            )
            val coolCenter = Offset(
                x = size.width * (0.78f + 0.12f * sin(phase * 0.8f)),
                y = size.height * (0.72f + 0.09f * cos(phase * 0.8f)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EmberOrange.copy(alpha = 0.24f), Color.Transparent),
                    center = emberCenter,
                    radius = size.maxDimension * 0.48f,
                ),
                center = emberCenter,
                radius = size.maxDimension * 0.48f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4F46E5).copy(alpha = 0.18f), Color.Transparent),
                    center = coolCenter,
                    radius = size.maxDimension * 0.44f,
                ),
                center = coolCenter,
                radius = size.maxDimension * 0.44f,
            )
        }

        // Cinematic dark vignette for crisp text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.45f),
                            ObsidianVoid.copy(alpha = 0.72f),
                            ObsidianVoid.copy(alpha = 0.94f),
                        ),
                    ),
                ),
        )

        content()
    }
}

/**
 * Floating translucent authentication container with specular edge reflection.
 */
@Composable
fun LiquidGlassAuthPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        tone = GlassTone.DARK,
        elevation = 24.dp,
        borderColor = GlassBorderLight,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            content = content,
        )
    }
}

/**
 * Accessible frosted text input for auth, profile, and form screens.
 */
@Composable
fun LiquidGlassInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    helperText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null,
    onImeAction: () -> Unit = {},
    trailingContent: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = when {
            !errorText.isNullOrBlank() -> StatusError.copy(alpha = 0.8f)
            focused -> EmberOrange.copy(alpha = 0.82f)
            else -> GlassBorderSubtle
        },
        animationSpec = MotionSystem.snappySpring(),
        label = "inputBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            focused -> Color(0x28FFFFFF)
            else -> GlassFillSubtle
        },
        animationSpec = MotionSystem.snappySpring(),
        label = "inputBg",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (focused) EmberOrangeBright else TextSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .border(width = if (focused || !errorText.isNullOrBlank()) 1.25.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
                .padding(start = 14.dp, end = if (trailingContent != null) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = when {
                        !errorText.isNullOrBlank() -> StatusError
                        focused -> EmberOrange
                        else -> TextTertiary
                    },
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = singleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(EmberOrange),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() },
                        onSearch = { onImeAction() },
                        onSend = { onImeAction() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                )
            }
            if (trailingContent != null) {
                trailingContent()
            }
        }
        AnimatedVisibility(
            visible = !errorText.isNullOrBlank() || !helperText.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Text(
                text = errorText ?: helperText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (!errorText.isNullOrBlank()) StatusError else TextTertiary,
                modifier = Modifier.padding(start = 6.dp, top = 5.dp),
            )
        }
    }
}

/**
 * Frosted password input with visibility toggle and optional real-time strength meter.
 */
@Composable
fun LiquidGlassPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    strength: PasswordStrength? = null,
    imeAction: ImeAction = ImeAction.Done,
    enabled: Boolean = true,
    testTag: String? = null,
    onImeAction: () -> Unit = {},
) {
    var visible by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            !errorText.isNullOrBlank() -> StatusError.copy(alpha = 0.8f)
            focused -> EmberOrange.copy(alpha = 0.82f)
            else -> GlassBorderSubtle
        },
        animationSpec = MotionSystem.snappySpring(),
        label = "pwBorder",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (focused) EmberOrangeBright else TextSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (focused) Color(0x28FFFFFF) else GlassFillSubtle)
                .border(width = if (focused || !errorText.isNullOrBlank()) 1.25.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (focused) EmberOrange else TextTertiary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextTertiary,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(EmberOrange),
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = imeAction,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                )
            }
            IconButton(
                onClick = { visible = !visible },
                modifier = Modifier.testTag("${testTag ?: "password"}_toggle"),
            ) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (strength != null && strength != PasswordStrength.EMPTY) {
            val strengthColor by animateColorAsState(
                targetValue = when (strength) {
                    PasswordStrength.WEAK -> StatusError
                    PasswordStrength.FAIR -> StatusWarning
                    PasswordStrength.GOOD -> StatusInfo
                    PasswordStrength.STRONG -> StatusSuccess
                    PasswordStrength.EMPTY -> Color.Transparent
                },
                label = "strengthColor",
            )
            val animatedProgress by animateFloatAsState(
                targetValue = strength.progress,
                animationSpec = spring(),
                label = "strengthProgress",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(strengthColor),
                    )
                }
                Text(
                    text = strength.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = strengthColor,
                )
            }
        }

        AnimatedVisibility(visible = !errorText.isNullOrBlank()) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = StatusError,
                modifier = Modifier.padding(start = 6.dp, top = 5.dp),
            )
        }
    }
}

/**
 * Primary morphing Liquid Glass button with integrated loading spinner & press compression.
 */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    isPrimary: Boolean = true,
    testTag: String? = null,
) {
    LiquidButton(
        text = text,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        variant = if (isPrimary) LiquidButtonVariant.PRIMARY else LiquidButtonVariant.SECONDARY,
        status = if (isLoading) LiquidButtonStatus.LOADING else LiquidButtonStatus.IDLE,
        leadingIcon = leadingIcon,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        testTag = testTag,
    )
}

@Composable
fun LiquidGlassTabSwitcher(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassTabBar(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
    )
}

@Composable
fun LiquidGlassLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = EmberOrange,
) {
    CircularProgressIndicator(
        modifier = modifier.size(22.dp),
        strokeWidth = 2.4.dp,
        color = color,
        trackColor = color.copy(alpha = 0.18f),
    )
}

@Composable
fun LiquidGlassStatusIndicator(
    message: String,
    isError: Boolean = false,
    isSuccess: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        isError -> StatusError
        isSuccess -> StatusSuccess
        else -> StatusInfo
    }
    val icon = when {
        isError -> Icons.Rounded.ErrorOutline
        isSuccess -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.Info
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun LiquidGlassToast(
    message: String?,
    type: GlassNotificationType = GlassNotificationType.INFO,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassNotification(message = message, type = type, onDismiss = onDismiss, modifier = modifier)
}

@Composable
fun LiquidGlassVerificationCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tone = GlassTone.SUBTLE,
        content = content,
    )
}

@Composable
fun LiquidGlassBottomSheet(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassBottomSheet(onDismiss = onDismiss, title = title, content = content)
}
