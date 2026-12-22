package com.velvet.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.velvet.app.ui.theme.VelvetColors

@Composable
fun AmbientOledBackdrop(
    modifier: Modifier = Modifier,
    topGlowIntensity: Float = 0.28f,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = VelvetColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Subtle ambient OLED velvet light pool at top-left
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accentGlow.copy(alpha = topGlowIntensity),
                            palette.surfaceElevated.copy(alpha = 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(220f, 120f),
                        radius = 950f,
                    ),
                ),
        )
        content()
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    focused: Boolean = false,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = VelvetColors.current
    val fillBrush = remember(palette, strong, focused) {
        val baseTop = if (strong) palette.glassFillStrong else palette.glassFill
        val baseBottom = if (focused) palette.accent.copy(alpha = 0.14f) else Color(0x0AFFFFFF)
        Brush.linearGradient(
            colors = listOf(baseTop, baseBottom),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
    val borderBrush = remember(palette, focused) {
        if (focused) {
            Brush.linearGradient(
                colors = listOf(palette.glassBorderFocused, palette.accent.copy(alpha = 0.7f)),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    palette.glassBorder.copy(alpha = 0.38f),
                    palette.glassBorder.copy(alpha = 0.08f),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xB8050508))
            .background(fillBrush)
            .border(width = if (focused) 1.5.dp else borderWidth, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun VelvetPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val palette = VelvetColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isFocused -> 1.04f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "btnScale",
    )

    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(
                        colors = listOf(palette.accent, palette.accent.copy(alpha = 0.82f)),
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(Color(0x33FFFFFF), Color(0x22FFFFFF)),
                    )
                },
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.25f),
                shape = shape,
            )
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) palette.onAccent else palette.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) palette.onAccent else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun VelvetGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    accentTint: Boolean = false,
) {
    val palette = VelvetColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isFocused -> 1.04f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassBtnScale",
    )

    val contentColor = when {
        !enabled -> palette.textMuted
        accentTint -> palette.accentSoft
        else -> palette.textPrimary
    }

    GlassPanel(
        modifier = modifier
            .scale(scale)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(16.dp),
        strong = isFocused || accentTint,
        focused = isFocused,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun VelvetGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    size: Dp = 44.dp,
) {
    val palette = VelvetColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.92f
            isFocused -> 1.1f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iconScale",
    )

    GlassPanel(
        modifier = modifier
            .size(size)
            .scale(scale)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = CircleShape,
        strong = active || isFocused,
        focused = isFocused,
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) palette.accentSoft else palette.textPrimary,
            modifier = Modifier
                .size(20.dp)
                .align(Alignment.Center),
        )
    }
}

@Composable
fun VelvetGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val palette = VelvetColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> palette.accent.copy(alpha = 0.24f)
            isFocused -> palette.glassFillStrong
            else -> palette.glassFill
        },
        animationSpec = tween(220),
        label = "chipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> palette.glassBorderFocused
            selected -> palette.accent
            else -> palette.glassBorder
        },
        animationSpec = tween(220),
        label = "chipBorder",
    )

    Surface(
        modifier = modifier
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused || selected) 1.3.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) palette.accentSoft else palette.textSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.textPrimary else palette.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun VelvetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val palette = VelvetColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, color = palette.textSecondary) },
        placeholder = { Text(placeholder, color = palette.textMuted) },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(20.dp)) }
        },
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.glassBorder,
            focusedContainerColor = Color(0xCC0A0A0F),
            unfocusedContainerColor = Color(0x990A0A0F),
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
        ),
    )
}

data class VelvetNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun FloatingGlassNavBar(
    items: List<VelvetNavItem>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VelvetColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            shape = RoundedCornerShape(28.dp),
            strong = true,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "navScale",
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) palette.accent.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = tween(250),
                        label = "navBg",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) palette.accentSoft else palette.textSecondary,
                        animationSpec = tween(220),
                        label = "navTint",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .scale(scale)
                            .clip(RoundedCornerShape(20.dp))
                            .background(bgColor)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(item.route) },
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) palette.textPrimary else palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TvGlassNavRail(
    items: List<VelvetNavItem>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VelvetColors.current
    GlassPanel(
        modifier = modifier
            .fillMaxHeight()
            .width(196.dp)
            .padding(vertical = 18.dp, horizontal = 12.dp),
        shape = RoundedCornerShape(26.dp),
        strong = true,
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VelvetWordmark(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                emblemSize = 28.dp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            items.forEach { item ->
                val selected = currentRoute == item.route
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isFocused) 1.04f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "tvNavScale",
                )
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isFocused -> palette.accent.copy(alpha = 0.30f)
                        selected -> palette.accent.copy(alpha = 0.16f)
                        else -> Color.Transparent
                    },
                    animationSpec = tween(180),
                    label = "tvNavBg",
                )
                val borderWidth by animateDpAsState(
                    targetValue = if (isFocused) 1.5.dp else 0.dp,
                    label = "tvNavBorder",
                )
                val shape = RoundedCornerShape(14.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(scale)
                        .clip(shape)
                        .background(bgColor)
                        .then(
                            if (borderWidth > 0.dp) {
                                Modifier.border(borderWidth, palette.glassBorderFocused, shape)
                            } else {
                                Modifier
                            },
                        )
                        .focusable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(item.route) },
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected || isFocused) palette.accentSoft else palette.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected || isFocused) palette.textPrimary else palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
