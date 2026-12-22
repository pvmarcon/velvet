package com.velvet.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.theme.VelvetColors

/**
 * Pure OLED #000000 backdrop with an ultra-restrained Linear top wash (no neon corner blobs).
 */
@Composable
fun AmbientOledBackdrop(
    modifier: Modifier = Modifier,
    topGlowIntensity: Float = 0.08f,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = VelvetColors.current
    val clamped = topGlowIntensity.coerceIn(0f, 0.12f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.accentGlow.copy(alpha = clamped),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
        content()
    }
}

/**
 * Linear + Apple hairline frosted dark glass container.
 * Uses architectural 12dp radii and razor-thin 0.5dp top-lit borders instead of heavy bubbly pills.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    strong: Boolean = false,
    focused: Boolean = false,
    borderWidth: Dp = 0.5.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = VelvetColors.current
    val fillColor = if (strong) palette.glassFillStrong else palette.glassFill
    val borderBrush = remember(palette, focused) {
        if (focused) {
            Brush.verticalGradient(
                colors = listOf(palette.glassBorderFocused, palette.accent.copy(alpha = 0.65f)),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.05f),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .border(width = if (focused) 1.dp else borderWidth, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Linear-style grouped section container with uppercase tracking label and hairline dividers.
 */
@Composable
fun LinearSectionGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = VelvetColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(0.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

@Composable
fun LinearHairlineDivider(modifier: Modifier = Modifier) {
    val palette = VelvetColors.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = palette.hairline,
    )
}

/**
 * High-contrast Apple-inspired primary action button (crisp white surface, tight 10dp corners).
 */
@Composable
fun VelvetPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    useAccentFill: Boolean = false,
) {
    val palette = VelvetColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.975f
            isFocused -> 1.03f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btnScale",
    )

    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        !enabled -> Color(0x1FFFFFFF)
        useAccentFill -> palette.accent
        else -> Color(0xFFF5F5F7)
    }
    val contentColor = when {
        !enabled -> palette.textMuted
        useAccentFill -> palette.onAccent
        else -> Color(0xFF000000)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (isFocused) 1.5.dp else 0.5.dp,
                color = if (isFocused) palette.accent else Color.White.copy(alpha = 0.18f),
                shape = shape,
            )
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Quiet frosted glass secondary button (Linear/Apple style).
 */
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
            isPressed -> 0.975f
            isFocused -> 1.03f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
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
        shape = RoundedCornerShape(10.dp),
        strong = isFocused || accentTint,
        focused = isFocused,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(17.dp),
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
    size: Dp = 40.dp,
) {
    val palette = VelvetColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isFocused -> 1.08f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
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
        shape = RoundedCornerShape(10.dp),
        strong = active || isFocused,
        focused = isFocused,
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) palette.accentSoft else palette.textPrimary,
            modifier = Modifier
                .size(19.dp)
                .align(Alignment.Center),
        )
    }
}

/**
 * Linear-style crisp segmented filter chip (8dp corners, subtle monochrome highlight).
 */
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
            selected -> Color(0xFF1D1D22)
            isFocused -> Color(0xFF16161B)
            else -> Color(0xFF0A0A0D)
        },
        animationSpec = tween(180),
        label = "chipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> palette.glassBorderFocused
            selected -> Color.White.copy(alpha = 0.24f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(180),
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
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 1.dp else 0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) palette.textPrimary else palette.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
        label = { Text(label, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium) },
        placeholder = { Text(placeholder, color = palette.textMuted, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(18.dp)) }
        },
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.White.copy(alpha = 0.34f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
            focusedContainerColor = Color(0xFF0C0C10),
            unfocusedContainerColor = Color(0xFF09090C),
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

/**
 * Sleek Apple iOS / Linear frosted bottom bar — crisp edge-to-edge hairline top border, zero chunky pill bloat.
 */
@Composable
fun FloatingGlassNavBar(
    items: List<VelvetNavItem>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VelvetColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xEB070709)),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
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
                val tint by animateColorAsState(
                    targetValue = if (selected) palette.textPrimary else palette.textMuted,
                    animationSpec = tween(180),
                    label = "navTint",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .scale(scale)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(item.route) },
                        )
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.accent else Color.Transparent),
                    )
                }
            }
        }
    }
}

/**
 * Linear-inspired architectural sidebar rail for Android TV & wide screens.
 */
@Composable
fun TvGlassNavRail(
    items: List<VelvetNavItem>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = VelvetColors.current
    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(196.dp)
                .background(Color(0xFF060608))
                .padding(horizontal = 12.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VelvetWordmark(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                emblemSize = 24.dp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            items.forEach { item ->
                val selected = currentRoute == item.route
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isFocused -> Color(0xFF1A1A20)
                        selected -> Color(0xFF121216)
                        else -> Color.Transparent
                    },
                    animationSpec = tween(160),
                    label = "tvNavBg",
                )
                val shape = RoundedCornerShape(8.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(bgColor)
                        .then(
                            if (isFocused) {
                                Modifier.border(0.75.dp, Color.White.copy(alpha = 0.28f), shape)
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
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.accent else Color.Transparent),
                    )
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected || isFocused) palette.textPrimary else palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected || isFocused) FontWeight.Medium else FontWeight.Normal,
                        color = if (selected || isFocused) palette.textPrimary else palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(palette.hairline),
        )
    }
}
