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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.theme.VelvetColors
import com.velvet.app.ui.theme.VelvetPalette

/**
 * Velvet Occult Triple-Cross V Sigil — inspired by Thee Temple ov Psychick Youth,
 * Industrial Records austerity, Swans monoliths, and Neofolk woodcut symmetry.
 */
@Composable
fun VelvetEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    animatedGlow: Boolean = false,
) {
    val palette = VelvetColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "velvetPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = if (animatedGlow) 0.55f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Canvas(modifier = modifier.size(size)) {
        drawVelvetOccultSigil(
            palette = palette,
            accentIntensity = pulseAlpha,
        )
    }
}

internal fun DrawScope.drawVelvetOccultSigil(
    palette: VelvetPalette,
    accentIntensity: Float = 1f,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val unit = minOf(w, h)
    val bone = palette.textPrimary
    val ritualAccent = palette.accent.copy(alpha = accentIntensity.coerceIn(0f, 1f))

    val sealRadius = unit * 0.43f
    val hairline = (unit * 0.018f).coerceAtLeast(1.0f)
    val spineWidth = (unit * 0.044f).coerceAtLeast(1.8f)
    val barWidth = (unit * 0.036f).coerceAtLeast(1.4f)
    val vWidth = (unit * 0.052f).coerceAtLeast(2.0f)

    // Fractured ritual seal circle (two opposing arcs broken at polar openings)
    val sealTopLeft = Offset(cx - sealRadius, cy - sealRadius)
    val sealSize = Size(sealRadius * 2f, sealRadius * 2f)
    drawArc(
        color = bone.copy(alpha = 0.34f),
        startAngle = -68f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = sealTopLeft,
        size = sealSize,
        style = Stroke(width = hairline, cap = StrokeCap.Butt),
    )
    drawArc(
        color = bone.copy(alpha = 0.34f),
        startAngle = 112f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = sealTopLeft,
        size = sealSize,
        style = Stroke(width = hairline, cap = StrokeCap.Butt),
    )

    // Vertical ritual spine
    val spineTop = cy - unit * 0.45f
    val spineBottom = cy + unit * 0.45f
    drawLine(
        color = bone,
        start = Offset(cx, spineTop),
        end = Offset(cx, spineBottom),
        strokeWidth = spineWidth,
        cap = StrokeCap.Square,
    )

    // Triple occult crossbars (Psychick Cross lineage)
    val bar1Y = cy - unit * 0.31f
    val bar2Y = cy - unit * 0.14f
    val bar3Y = cy + unit * 0.04f

    drawLine(
        color = bone,
        start = Offset(cx - unit * 0.15f, bar1Y),
        end = Offset(cx + unit * 0.15f, bar1Y),
        strokeWidth = barWidth,
        cap = StrokeCap.Square,
    )
    drawLine(
        color = bone,
        start = Offset(cx - unit * 0.30f, bar2Y),
        end = Offset(cx + unit * 0.30f, bar2Y),
        strokeWidth = barWidth * 1.1f,
        cap = StrokeCap.Square,
    )
    drawLine(
        color = ritualAccent,
        start = Offset(cx - unit * 0.17f, bar3Y),
        end = Offset(cx + unit * 0.17f, bar3Y),
        strokeWidth = barWidth,
        cap = StrokeCap.Square,
    )

    // Monolithic angular Velvet 'V' intersecting the triple cross
    val vTopY = cy - unit * 0.23f
    val vApexY = cy + unit * 0.37f
    val vHalf = unit * 0.33f
    val vPath = Path().apply {
        moveTo(cx - vHalf, vTopY)
        lineTo(cx, vApexY)
        lineTo(cx + vHalf, vTopY)
    }
    drawPath(
        path = vPath,
        color = bone,
        style = Stroke(width = vWidth, cap = StrokeCap.Square, join = StrokeJoin.Miter),
    )

    // Woodcut angular serifs at top of V
    val serifHalf = unit * 0.055f
    drawLine(
        color = bone,
        start = Offset(cx - vHalf - serifHalf, vTopY),
        end = Offset(cx - vHalf + serifHalf, vTopY),
        strokeWidth = barWidth * 0.85f,
        cap = StrokeCap.Square,
    )
    drawLine(
        color = bone,
        start = Offset(cx + vHalf - serifHalf, vTopY),
        end = Offset(cx + vHalf + serifHalf, vTopY),
        strokeWidth = barWidth * 0.85f,
        cap = StrokeCap.Square,
    )

    // Hollow ritual diamond / eye at the central nexus
    val d = unit * 0.082f
    val diamond = Path().apply {
        moveTo(cx, bar2Y - d)
        lineTo(cx + d, bar2Y)
        lineTo(cx, bar2Y + d)
        lineTo(cx - d, bar2Y)
        close()
    }
    drawPath(path = diamond, color = Color.Black)
    drawPath(
        path = diamond,
        color = ritualAccent,
        style = Stroke(width = barWidth * 0.78f, join = StrokeJoin.Miter),
    )

    // Core bone dot inside nexus
    val core = unit * 0.022f
    val innerDiamond = Path().apply {
        moveTo(cx, bar2Y - core)
        lineTo(cx + core, bar2Y)
        lineTo(cx, bar2Y + core)
        lineTo(cx - core, bar2Y)
        close()
    }
    drawPath(path = innerDiamond, color = bone)

    // Lower spearhead barb at foot of spine
    val barb = unit * 0.044f
    val barbPath = Path().apply {
        moveTo(cx, spineBottom - barb)
        lineTo(cx + barb * 0.75f, spineBottom)
        lineTo(cx, spineBottom + barb)
        lineTo(cx - barb * 0.75f, spineBottom)
        close()
    }
    drawPath(path = barbPath, color = ritualAccent)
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
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        VelvetEmblem(size = emblemSize, animatedGlow = animatedGlow)
        Text(
            text = "VELVET",
            color = palette.textPrimary,
            fontSize = fontSize,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Normal,
            letterSpacing = 3.2.sp,
        )
    }
}
