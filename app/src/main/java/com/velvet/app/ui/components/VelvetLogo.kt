package com.velvet.app.ui.components

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.theme.VelvetColors
import com.velvet.app.ui.theme.VelvetPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Velvet Mathematical Astrolabe / Nabla Sigil (∇ + ∀ + celestial compass geometry).
 * Scales cleanly from 20dp nav marks up to full-screen hero branding.
 */
@Composable
fun VelvetEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    animatedGlow: Boolean = false,
) {
    val palette = VelvetColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "velvetAstrolabe")
    val slowDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (animatedGlow) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "slowDrift",
    )

    Canvas(modifier = modifier.size(size)) {
        drawVelvetSigil(
            palette = palette,
            ringRotationDeg = slowDrift,
        )
    }
}

internal fun DrawScope.drawVelvetSigil(
    palette: VelvetPalette,
    ringRotationDeg: Float = 0f,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val unit = minOf(w, h)
    val outerRadius = unit * 0.44f
    val innerCircleRadius = unit * 0.145f
    val hairline = (unit * 0.017f).coerceAtLeast(1.1f)
    val primaryStroke = (unit * 0.052f).coerceAtLeast(2.0f)
    val secondaryStroke = (unit * 0.025f).coerceAtLeast(1.25f)

    // Outer celestial astrolabe ring + subtle compass graduations
    rotate(degrees = ringRotationDeg, pivot = Offset(cx, cy)) {
        drawCircle(
            color = Color(0xFFE4E4E7).copy(alpha = 0.30f),
            radius = outerRadius,
            center = Offset(cx, cy),
            style = Stroke(width = hairline),
        )

        // 4 cardinal compass ticks
        val cardinalLen = unit * 0.055f
        for (deg in listOf(0, 90, 180, 270)) {
            val rad = Math.toRadians(deg.toDouble())
            val start = Offset(
                cx + (outerRadius - cardinalLen * 0.45f) * cos(rad).toFloat(),
                cy + (outerRadius - cardinalLen * 0.45f) * sin(rad).toFloat(),
            )
            val end = Offset(
                cx + (outerRadius + cardinalLen * 0.55f) * cos(rad).toFloat(),
                cy + (outerRadius + cardinalLen * 0.55f) * sin(rad).toFloat(),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = start,
                end = end,
                strokeWidth = hairline * 1.15f,
                cap = StrokeCap.Round,
            )
        }

        // 4 subtle diagonal sacred-geometry notches
        val diagLen = unit * 0.04f
        for (deg in listOf(45, 135, 225, 315)) {
            val rad = Math.toRadians(deg.toDouble())
            val start = Offset(
                cx + (outerRadius - diagLen) * cos(rad).toFloat(),
                cy + (outerRadius - diagLen) * sin(rad).toFloat(),
            )
            val end = Offset(
                cx + outerRadius * cos(rad).toFloat(),
                cy + outerRadius * sin(rad).toFloat(),
            )
            drawLine(
                color = palette.accentSoft.copy(alpha = 0.32f),
                start = start,
                end = end,
                strokeWidth = hairline * 0.9f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Subtle vertical meridian axis
    drawLine(
        color = Color.White.copy(alpha = 0.16f),
        start = Offset(cx, cy - outerRadius * 0.72f),
        end = Offset(cx, cy + outerRadius * 0.72f),
        strokeWidth = hairline * 0.85f,
    )

    // Ancient horizon chord / Universal Quantifier bar (∀)
    val chordY = cy - unit * 0.085f
    drawLine(
        color = palette.accentSoft.copy(alpha = 0.42f),
        start = Offset(cx - unit * 0.29f, chordY),
        end = Offset(cx + unit * 0.29f, chordY),
        strokeWidth = hairline * 1.05f,
        cap = StrokeCap.Round,
    )

    // Inscribed tangent geometry circle
    drawCircle(
        color = Color(0xFFE4E4E7).copy(alpha = 0.50f),
        radius = innerCircleRadius,
        center = Offset(cx, cy - unit * 0.04f),
        style = Stroke(width = hairline * 1.1f),
    )

    // Upper Nabla (∇) closing hairline
    val topY = cy - unit * 0.255f
    val apexY = cy + unit * 0.34f
    val outerHalfSpan = unit * 0.34f
    drawLine(
        color = Color.White.copy(alpha = 0.42f),
        start = Offset(cx - outerHalfSpan * 0.80f, topY),
        end = Offset(cx + outerHalfSpan * 0.80f, topY),
        strokeWidth = hairline * 1.15f,
        cap = StrokeCap.Round,
    )

    // Primary Nabla / V monogram vector
    val outerV = Path().apply {
        moveTo(cx - outerHalfSpan, topY)
        lineTo(cx, apexY)
        lineTo(cx + outerHalfSpan, topY)
    }
    drawPath(
        path = outerV,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFE4E4E7), palette.accentSoft),
            startY = topY,
            endY = apexY,
        ),
        style = Stroke(
            width = primaryStroke,
            cap = StrokeCap.Round,
            join = StrokeJoin.Miter,
        ),
    )

    // Inner precision V echo (architectural double-line)
    val innerHalfSpan = unit * 0.215f
    val innerTopY = topY + unit * 0.045f
    val innerApexY = cy + unit * 0.175f
    val innerV = Path().apply {
        moveTo(cx - innerHalfSpan, innerTopY)
        lineTo(cx, innerApexY)
        lineTo(cx + innerHalfSpan, innerTopY)
    }
    drawPath(
        path = innerV,
        color = palette.accent.copy(alpha = 0.78f),
        style = Stroke(
            width = secondaryStroke,
            cap = StrokeCap.Round,
            join = StrokeJoin.Miter,
        ),
    )

    // Central mathematical origin singularity
    drawCircle(
        color = Color.White,
        radius = (unit * 0.036f).coerceAtLeast(1.8f),
        center = Offset(cx, cy - unit * 0.04f),
    )

    // Lower apex vertex point
    drawCircle(
        color = palette.accentSoft,
        radius = (unit * 0.024f).coerceAtLeast(1.2f),
        center = Offset(cx, apexY),
    )
}

@Composable
fun VelvetWordmark(
    modifier: Modifier = Modifier,
    emblemSize: Dp = 28.dp,
    fontSize: TextUnit = 17.sp,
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
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.2).sp,
        )
    }
}
