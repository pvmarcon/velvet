package com.velvet.app.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val PrecisionOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val HarmonicEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Choreographed geometric construction splash screen:
 * 1. Singularity origin & orthogonal mathematical drafting axes appear in pure OLED black.
 * 2. Outer celestial astrolabe ring traces 360° while degree graduations rotate into cardinal alignment.
 * 3. Twin Nabla / V vectors draft synchronously to the lower apex; inscribed tangent circle & ∀ chord lock in.
 * 4. Harmonic resonance ring pulses once while temporary drafting guides dissolve, revealing the finished Velvet Sigil.
 */
@Composable
fun VelvetSplashScreen(
    onFinished: () -> Unit,
) {
    val palette = VelvetColors.current
    val currentOnFinished by rememberUpdatedState(onFinished)

    val originAlpha = remember { Animatable(0f) }
    val draftingGuideProgress = remember { Animatable(0f) }
    val draftingGuideAlpha = remember { Animatable(1f) }
    val outerRingSweep = remember { Animatable(0f) }
    val astrolabeRotation = remember { Animatable(-28f) }
    val sigilTrace = remember { Animatable(0f) }
    val innerGeometryProgress = remember { Animatable(0f) }
    val harmonicPulse = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(10f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: Singularity origin & mathematical axes
        launch { originAlpha.animateTo(1f, tween(340, easing = PrecisionOut)) }
        launch { draftingGuideProgress.animateTo(1f, tween(520, easing = PrecisionOut)) }

        // Phase 2: Astrolabe ring trace & angular calibration
        delay(140)
        launch { outerRingSweep.animateTo(1f, tween(760, easing = PrecisionOut)) }
        launch { astrolabeRotation.animateTo(0f, tween(980, easing = PrecisionOut)) }

        // Phase 3: Nabla / V sigil drafting toward apex
        delay(320)
        launch { sigilTrace.animateTo(1f, tween(680, easing = HarmonicEase)) }

        delay(260)
        launch { innerGeometryProgress.animateTo(1f, tween(560, easing = PrecisionOut)) }

        // Phase 4: Vertex convergence resonance + dissolve temporary construction guides
        delay(340)
        launch { harmonicPulse.animateTo(1f, tween(780, easing = PrecisionOut)) }
        launch { draftingGuideAlpha.animateTo(0f, tween(520)) }

        // Phase 5: Architectural monograph wordmark reveal
        launch { wordmarkAlpha.animateTo(1f, tween(480, easing = PrecisionOut)) }
        launch { wordmarkOffsetY.animateTo(0f, tween(520, easing = PrecisionOut)) }

        delay(880)
        exitAlpha.animateTo(0f, tween(240))
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .alpha(exitAlpha.value),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val unit = minOf(w, h) * 0.68f
                    val outerRadius = unit * 0.44f
                    val astrolabeOrbitRadius = unit * 0.56f
                    val innerCircleRadius = unit * 0.145f
                    val hairline = 1.15.dp.toPx()
                    val fineGuide = 0.75.dp.toPx()
                    val primaryStroke = 2.8.dp.toPx()
                    val secondaryStroke = 1.4.dp.toPx()

                    val topY = cy - unit * 0.255f
                    val apexY = cy + unit * 0.34f
                    val outerHalfSpan = unit * 0.34f
                    val innerHalfSpan = unit * 0.215f
                    val innerTopY = topY + unit * 0.045f
                    val innerApexY = cy + unit * 0.175f
                    val chordY = cy - unit * 0.085f
                    val centerDotPos = Offset(cx, cy - unit * 0.04f)

                    // 1. Temporary mathematical drafting axes & golden-ratio crosshairs (dissolve after lock)
                    val guideA = draftingGuideAlpha.value
                    val guideP = draftingGuideProgress.value
                    if (guideA > 0.01f && guideP > 0f) {
                        val axisReach = unit * 0.66f * guideP
                        drawLine(
                            color = Color.White.copy(alpha = 0.10f * guideA),
                            start = Offset(cx, cy - axisReach),
                            end = Offset(cx, cy + axisReach),
                            strokeWidth = fineGuide,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f * guideA),
                            start = Offset(cx - axisReach, cy),
                            end = Offset(cx + axisReach, cy),
                            strokeWidth = fineGuide,
                        )
                        // Faint drafting crosshairs at triangle vertices
                        val crossSize = 4.dp.toPx()
                        val vertices = listOf(
                            Offset(cx - outerHalfSpan, topY),
                            Offset(cx + outerHalfSpan, topY),
                            Offset(cx, apexY),
                        )
                        vertices.forEach { pt ->
                            drawLine(
                                color = palette.accentSoft.copy(alpha = 0.32f * guideA * guideP),
                                start = Offset(pt.x - crossSize, pt.y),
                                end = Offset(pt.x + crossSize, pt.y),
                                strokeWidth = fineGuide,
                            )
                            drawLine(
                                color = palette.accentSoft.copy(alpha = 0.32f * guideA * guideP),
                                start = Offset(pt.x, pt.y - crossSize),
                                end = Offset(pt.x, pt.y + crossSize),
                                strokeWidth = fineGuide,
                            )
                        }
                    }

                    // 2. Rotating faint astrolabe degree ring (24 mathematical graduations)
                    val ringSweep = outerRingSweep.value
                    if (ringSweep > 0.01f) {
                        rotate(degrees = astrolabeRotation.value, pivot = Offset(cx, cy)) {
                            // Subtle outer degree ring that fades slightly after calibration
                            val dialAlpha = (0.26f * ringSweep) * (0.45f + 0.55f * guideA)
                            for (i in 0 until 24) {
                                val deg = i * 15.0
                                val rad = Math.toRadians(deg)
                                val isCardinal = i % 6 == 0
                                val tickLen = if (isCardinal) 6.dp.toPx() else 2.5.dp.toPx()
                                val r0 = astrolabeOrbitRadius - tickLen * 0.5f
                                val r1 = astrolabeOrbitRadius + tickLen * 0.5f
                                drawLine(
                                    color = if (isCardinal) {
                                        Color.White.copy(alpha = dialAlpha * 1.5f)
                                    } else {
                                        Color.White.copy(alpha = dialAlpha * 0.65f)
                                    },
                                    start = Offset(cx + r0 * cos(rad).toFloat(), cy + r0 * sin(rad).toFloat()),
                                    end = Offset(cx + r1 * cos(rad).toFloat(), cy + r1 * sin(rad).toFloat()),
                                    strokeWidth = if (isCardinal) hairline else fineGuide,
                                    cap = StrokeCap.Round,
                                )
                            }

                            // Main celestial ring tracing 360° from North (-90°)
                            drawArc(
                                color = Color(0xFFE4E4E7).copy(alpha = 0.32f),
                                startAngle = -90f,
                                sweepAngle = 360f * ringSweep,
                                useCenter = false,
                                topLeft = Offset(cx - outerRadius, cy - outerRadius),
                                size = Size(outerRadius * 2f, outerRadius * 2f),
                                style = Stroke(width = hairline, cap = StrokeCap.Round),
                            )

                            // Cardinal ticks on primary ring
                            val tickAlpha = ((ringSweep - 0.35f) / 0.65f).coerceIn(0f, 1f)
                            if (tickAlpha > 0f) {
                                val cLen = unit * 0.055f
                                for (deg in listOf(0, 90, 180, 270)) {
                                    val rad = Math.toRadians(deg.toDouble())
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.55f * tickAlpha),
                                        start = Offset(
                                            cx + (outerRadius - cLen * 0.45f) * cos(rad).toFloat(),
                                            cy + (outerRadius - cLen * 0.45f) * sin(rad).toFloat(),
                                        ),
                                        end = Offset(
                                            cx + (outerRadius + cLen * 0.55f) * cos(rad).toFloat(),
                                            cy + (outerRadius + cLen * 0.55f) * sin(rad).toFloat(),
                                        ),
                                        strokeWidth = hairline * 1.1f,
                                        cap = StrokeCap.Round,
                                    )
                                }
                                val dLen = unit * 0.04f
                                for (deg in listOf(45, 135, 225, 315)) {
                                    val rad = Math.toRadians(deg.toDouble())
                                    drawLine(
                                        color = palette.accentSoft.copy(alpha = 0.34f * tickAlpha),
                                        start = Offset(
                                            cx + (outerRadius - dLen) * cos(rad).toFloat(),
                                            cy + (outerRadius - dLen) * sin(rad).toFloat(),
                                        ),
                                        end = Offset(
                                            cx + outerRadius * cos(rad).toFloat(),
                                            cy + outerRadius * sin(rad).toFloat(),
                                        ),
                                        strokeWidth = hairline * 0.9f,
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                        }
                    }

                    // 3. Permanent subtle inner meridian + horizon chord (∀) + inscribed tangent circle
                    val innerP = innerGeometryProgress.value
                    if (innerP > 0.01f) {
                        val merReach = outerRadius * 0.72f * innerP
                        drawLine(
                            color = Color.White.copy(alpha = 0.16f * innerP),
                            start = Offset(cx, cy - merReach),
                            end = Offset(cx, cy + merReach),
                            strokeWidth = fineGuide,
                        )

                        val chordHalf = unit * 0.29f * innerP
                        drawLine(
                            color = palette.accentSoft.copy(alpha = 0.44f * innerP),
                            start = Offset(cx - chordHalf, chordY),
                            end = Offset(cx + chordHalf, chordY),
                            strokeWidth = hairline,
                            cap = StrokeCap.Round,
                        )

                        // Upper Nabla closing line
                        val capHalf = outerHalfSpan * 0.80f * innerP
                        drawLine(
                            color = Color.White.copy(alpha = 0.42f * innerP),
                            start = Offset(cx - capHalf, topY),
                            end = Offset(cx + capHalf, topY),
                            strokeWidth = hairline * 1.05f,
                            cap = StrokeCap.Round,
                        )

                        // Inscribed tangent circle
                        drawArc(
                            color = Color(0xFFE4E4E7).copy(alpha = 0.50f),
                            startAngle = -90f,
                            sweepAngle = 360f * innerP,
                            useCenter = false,
                            topLeft = Offset(centerDotPos.x - innerCircleRadius, centerDotPos.y - innerCircleRadius),
                            size = Size(innerCircleRadius * 2f, innerCircleRadius * 2f),
                            style = Stroke(width = hairline * 1.05f),
                        )

                        // Inner precision V echo (accent vector)
                        val leftInner = Path().apply {
                            moveTo(cx - innerHalfSpan, innerTopY)
                            lineTo(cx, innerApexY)
                        }
                        val rightInner = Path().apply {
                            moveTo(cx + innerHalfSpan, innerTopY)
                            lineTo(cx, innerApexY)
                        }
                        val innerSeg = Path()
                        val pm = PathMeasure()
                        pm.setPath(leftInner, false)
                        pm.getSegment(0f, pm.length * innerP, innerSeg, true)
                        drawPath(
                            path = innerSeg,
                            color = palette.accent.copy(alpha = 0.80f),
                            style = Stroke(width = secondaryStroke, cap = StrokeCap.Round),
                        )
                        innerSeg.reset()
                        pm.setPath(rightInner, false)
                        pm.getSegment(0f, pm.length * innerP, innerSeg, true)
                        drawPath(
                            path = innerSeg,
                            color = palette.accent.copy(alpha = 0.80f),
                            style = Stroke(width = secondaryStroke, cap = StrokeCap.Round),
                        )
                    }

                    // 4. Twin synchronous Nabla / V primary strokes drafting downward to converge at the apex
                    val traceP = sigilTrace.value
                    if (traceP > 0.01f) {
                        val strokeBrush = Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFE4E4E7), palette.accentSoft),
                            startY = topY,
                            endY = apexY,
                        )
                        val leftArm = Path().apply {
                            moveTo(cx - outerHalfSpan, topY)
                            lineTo(cx, apexY)
                        }
                        val rightArm = Path().apply {
                            moveTo(cx + outerHalfSpan, topY)
                            lineTo(cx, apexY)
                        }
                        val seg = Path()
                        val measure = PathMeasure()
                        measure.setPath(leftArm, false)
                        measure.getSegment(0f, measure.length * traceP, seg, true)
                        drawPath(
                            path = seg,
                            brush = strokeBrush,
                            style = Stroke(width = primaryStroke, cap = StrokeCap.Round, join = StrokeJoin.Miter),
                        )
                        seg.reset()
                        measure.setPath(rightArm, false)
                        measure.getSegment(0f, measure.length * traceP, seg, true)
                        drawPath(
                            path = seg,
                            brush = strokeBrush,
                            style = Stroke(width = primaryStroke, cap = StrokeCap.Round, join = StrokeJoin.Miter),
                        )

                        // Apex vertex node illuminates upon convergence
                        if (traceP > 0.88f) {
                            val apexAlpha = ((traceP - 0.88f) / 0.12f).coerceIn(0f, 1f)
                            drawCircle(
                                color = palette.accentSoft.copy(alpha = apexAlpha),
                                radius = 2.6.dp.toPx(),
                                center = Offset(cx, apexY),
                            )
                        }
                    }

                    // 5. Harmonic resonance ring expanding once on convergence
                    val pulse = harmonicPulse.value
                    if (pulse > 0.01f && pulse < 0.99f) {
                        val pulseRadius = outerRadius * (1.0f + 0.52f * pulse)
                        val pulseAlpha = (1f - pulse) * 0.34f
                        drawCircle(
                            color = palette.accentSoft.copy(alpha = pulseAlpha),
                            radius = pulseRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = fineGuide),
                        )
                    }

                    // 6. Central mathematical singularity origin point (O)
                    val oAlpha = originAlpha.value
                    if (oAlpha > 0f) {
                        drawCircle(
                            color = palette.accent.copy(alpha = 0.25f * oAlpha),
                            radius = 7.dp.toPx(),
                            center = centerDotPos,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = oAlpha),
                            radius = 2.8.dp.toPx(),
                            center = centerDotPos,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Architectural monograph wordmark + subtle mathematical nabla ornament
            Column(
                modifier = Modifier
                    .offset(y = wordmarkOffsetY.value.dp)
                    .alpha(wordmarkAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "VELVET",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 7.5.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(0.5.dp)
                            .background(Color.White.copy(alpha = 0.22f)),
                    )
                    Text(
                        text = "∇",
                        color = palette.accentSoft.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(0.5.dp)
                            .background(Color.White.copy(alpha = 0.22f)),
                    )
                }
            }
        }
    }
}
