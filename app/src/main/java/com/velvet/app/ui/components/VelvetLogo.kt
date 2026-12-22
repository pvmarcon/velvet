package com.velvet.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.theme.VelvetColors

@Composable
fun VelvetEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    animatedGlow: Boolean = false,
) {
    val palette = VelvetColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "velvetGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = if (animatedGlow) 0.22f else 0.16f,
        targetValue = if (animatedGlow) 0.52f else 0.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowAlpha",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Ambient radial aura behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = glowAlpha),
                    palette.accentGlow.copy(alpha = glowAlpha * 0.4f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.65f,
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.5f, h * 0.5f),
        )

        // Left Velvet silk ribbon
        val leftRibbon = Path().apply {
            moveTo(w * 0.16f, h * 0.18f)
            lineTo(w * 0.35f, h * 0.18f)
            lineTo(w * 0.54f, h * 0.78f)
            lineTo(w * 0.44f, h * 0.85f)
            cubicTo(
                w * 0.40f, h * 0.87f,
                w * 0.36f, h * 0.84f,
                w * 0.34f, h * 0.79f,
            )
            close()
        }
        drawPath(
            path = leftRibbon,
            brush = Brush.linearGradient(
                colors = listOf(palette.accentSoft, palette.accent, palette.accentGlow),
                start = Offset(w * 0.16f, h * 0.18f),
                end = Offset(w * 0.54f, h * 0.85f),
            ),
        )

        // Right overlapping glass ribbon
        val rightRibbon = Path().apply {
            moveTo(w * 0.65f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.18f)
            lineTo(w * 0.58f, h * 0.81f)
            cubicTo(
                w * 0.55f, h * 0.87f,
                w * 0.46f, h * 0.87f,
                w * 0.43f, h * 0.81f,
            )
            lineTo(w * 0.38f, h * 0.68f)
            close()
        }
        drawPath(
            path = rightRibbon,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.92f), palette.accentSoft, palette.accent),
                start = Offset(w * 0.84f, h * 0.18f),
                end = Offset(w * 0.43f, h * 0.85f),
            ),
        )

        // Specular edge reflection
        val gleam = Path().apply {
            moveTo(w * 0.65f, h * 0.18f)
            lineTo(w * 0.72f, h * 0.18f)
            lineTo(w * 0.51f, h * 0.68f)
            lineTo(w * 0.47f, h * 0.59f)
            close()
        }
        drawPath(
            path = gleam,
            color = Color.White.copy(alpha = 0.32f),
        )
    }
}

@Composable
fun VelvetWordmark(
    modifier: Modifier = Modifier,
    emblemSize: Dp = 26.dp,
    fontSize: TextUnit = 18.sp,
    animatedGlow: Boolean = false,
) {
    val palette = VelvetColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VelvetEmblem(size = emblemSize, animatedGlow = animatedGlow)
        Text(
            text = "Velvet",
            color = palette.textPrimary,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
        )
    }
}
