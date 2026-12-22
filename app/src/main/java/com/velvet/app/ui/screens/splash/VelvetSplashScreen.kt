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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

private val BrutalEase = CubicBezierEasing(0.14f, 1f, 0.28f, 1f)

/**
 * Ritual-Industrial / Noise / Neofolk Splash Transmission:
 * 1. Analog tape-floor noise & oscilloscope flicker engage over dead #000000 black.
 * 2. Vertical ritual spine & triple occult crossbars (TOPY Psychick Cross lineage) stamp into space.
 * 3. Twin monolithic Velvet V chevrons + fractured seal ring lock into place.
 * 4. Brief raw industrial signal micro-glitch (chromatic bone/oxblood offset) snaps into Swans-like stillness.
 * 5. Stark Neofolk Serif "VELVET" & Industrial catalog mark "╪  VLV · 23  ╪" appear.
 */
@Composable
fun VelvetSplashScreen(
    fullAnimation: Boolean = true,
    onFinished: () -> Unit,
) {
    val palette = VelvetColors.current
    val currentOnFinished by rememberUpdatedState(onFinished)

    val noiseAlpha = remember { Animatable(0f) }
    val spineProgress = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val bar1Progress = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val bar2Progress = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val bar3Progress = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val sealArcProgress = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val vTraceProgress = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val nexusAlpha = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val wordmarkAlpha = remember { Animatable(if (fullAnimation) 0f else 1f) }
    val wordmarkOffsetY = remember { Animatable(if (fullAnimation) 8f else 0f) }
    val exitAlpha = remember { Animatable(1f) }

    var noiseTick by remember { mutableIntStateOf(0) }
    var glitchShiftPx by remember { mutableFloatStateOf(0f) }
    var glitchFlashAlpha by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        if (!fullAnimation) {
            delay(420)
            exitAlpha.animateTo(0f, tween(180))
            currentOnFinished()
            return@LaunchedEffect
        }
        // Analog tape static ticker during opening signal phase
        val noiseTicker = launch {
            repeat(18) { step ->
                noiseTick = step
                delay(42)
            }
        }

        // Phase 1: Signal engages
        launch { noiseAlpha.animateTo(1f, tween(220)) }
        delay(120)

        // Phase 2: Vertical ritual spine slashes downward + fractured seal traces
        launch { spineProgress.animateTo(1f, tween(460, easing = BrutalEase)) }
        launch { sealArcProgress.animateTo(1f, tween(780, easing = BrutalEase)) }

        // Staggered triple occult crossbars snapping outward from the spine
        delay(180)
        launch { bar1Progress.animateTo(1f, tween(300, easing = BrutalEase)) }
        delay(100)
        launch { bar2Progress.animateTo(1f, tween(340, easing = BrutalEase)) }
        delay(110)
        launch { bar3Progress.animateTo(1f, tween(300, easing = BrutalEase)) }

        // Phase 3: Monolithic V chevrons trace down + nexus eye locks
        delay(80)
        launch { vTraceProgress.animateTo(1f, tween(520, easing = BrutalEase)) }
        delay(320)
        launch { nexusAlpha.animateTo(1f, tween(260)) }
        launch { noiseAlpha.animateTo(0.14f, tween(360)) }

        // Phase 4: Raw 3-frame industrial feedback micro-glitch lock (Throbbing Gristle / Boris energy)
        delay(190)
        glitchShiftPx = 7f
        glitchFlashAlpha = 0.42f
        delay(42)
        glitchShiftPx = -5f
        glitchFlashAlpha = 0.18f
        delay(38)
        glitchShiftPx = 2.5f
        glitchFlashAlpha = 0.08f
        delay(32)
        glitchShiftPx = 0f
        glitchFlashAlpha = 0f
        noiseTicker.cancel()

        // Phase 5: Austere Neofolk Serif wordmark & TOPY/Industrial catalog signature
        launch { wordmarkAlpha.animateTo(1f, tween(460, easing = BrutalEase)) }
        launch { wordmarkOffsetY.animateTo(0f, tween(480, easing = BrutalEase)) }

        delay(860)
        exitAlpha.animateTo(0f, tween(220))
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .alpha(exitAlpha.value),
        contentAlignment = Alignment.Center,
    ) {
        // Full-screen subtle analog tape scanlines + brief oscilloscope noise floor
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bone = palette.textPrimary
            val nAlpha = noiseAlpha.value

            // Permanent ultra-faint darkroom horizontal film/tape lines
            val scanStep = 5.dp.toPx()
            var sy = 0f
            while (sy < size.height) {
                drawLine(
                    color = bone.copy(alpha = 0.025f + glitchFlashAlpha * 0.06f),
                    start = Offset(0f, sy),
                    end = Offset(size.width, sy),
                    strokeWidth = 0.5.dp.toPx(),
                )
                sy += scanStep
            }

            // Analog oscilloscope interference wave during initial signal lock
            if (nAlpha > 0.02f) {
                val midY = size.height * 0.46f
                val wavePath = Path()
                val segments = 64
                val dx = size.width / segments
                for (i in 0..segments) {
                    val x = i * dx
                    val env = sin((i.toFloat() / segments) * Math.PI).toFloat()
                    val harmonic = sin((i * 0.85 + noiseTick * 2.3)).toFloat() * 9.dp.toPx()
                    val grit = (((i * 37 + noiseTick * 97) % 19) - 9) * 1.15f
                    val y = midY + (harmonic + grit) * env * nAlpha
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                drawPath(
                    path = wavePath,
                    color = bone.copy(alpha = 0.16f * nAlpha),
                    style = Stroke(width = 0.85.dp.toPx()),
                )
            }

            // Industrial corner registration crosshairs
            val margin = 28.dp.toPx()
            val cross = 6.dp.toPx()
            val regColor = bone.copy(alpha = 0.22f)
            val corners = listOf(
                Offset(margin, margin),
                Offset(size.width - margin, margin),
                Offset(margin, size.height - margin),
                Offset(size.width - margin, size.height - margin),
            )
            corners.forEach { pt ->
                drawLine(regColor, Offset(pt.x - cross, pt.y), Offset(pt.x + cross, pt.y), 0.75.dp.toPx())
                drawLine(regColor, Offset(pt.x, pt.y - cross), Offset(pt.x, pt.y + cross), 0.75.dp.toPx())
            }

            // Momentary glitch horizontal tear flash
            if (glitchFlashAlpha > 0.01f) {
                val tearY = size.height * 0.45f + (glitchShiftPx * 4f)
                drawLine(
                    color = palette.accent.copy(alpha = glitchFlashAlpha * 0.85f),
                    start = Offset(0f, tearY),
                    end = Offset(size.width, tearY),
                    strokeWidth = 1.4.dp.toPx(),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bone = palette.textPrimary
                    val ritualAccent = palette.accent

                    // Chromatic analog split ghost during micro-glitch frames
                    if (glitchShiftPx != 0f) {
                        drawAnimatedSigilLayer(
                            offsetX = glitchShiftPx,
                            boneColor = ritualAccent.copy(alpha = 0.55f),
                            accentColor = bone.copy(alpha = 0.45f),
                            spineP = spineProgress.value,
                            bar1P = bar1Progress.value,
                            bar2P = bar2Progress.value,
                            bar3P = bar3Progress.value,
                            sealP = sealArcProgress.value,
                            vP = vTraceProgress.value,
                            nexusA = nexusAlpha.value,
                        )
                        drawAnimatedSigilLayer(
                            offsetX = -glitchShiftPx * 0.7f,
                            boneColor = Color.White.copy(alpha = 0.35f),
                            accentColor = ritualAccent.copy(alpha = 0.45f),
                            spineP = spineProgress.value,
                            bar1P = bar1Progress.value,
                            bar2P = bar2Progress.value,
                            bar3P = bar3Progress.value,
                            sealP = sealArcProgress.value,
                            vP = vTraceProgress.value,
                            nexusA = nexusAlpha.value,
                        )
                    }

                    // Primary crisp Velvet Occult Triple-Cross V Sigil
                    drawAnimatedSigilLayer(
                        offsetX = 0f,
                        boneColor = bone,
                        accentColor = ritualAccent,
                        spineP = spineProgress.value,
                        bar1P = bar1Progress.value,
                        bar2P = bar2Progress.value,
                        bar3P = bar3Progress.value,
                        sealP = sealArcProgress.value,
                        vP = vTraceProgress.value,
                        nexusA = nexusAlpha.value,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .offset(y = wordmarkOffsetY.value.dp)
                    .alpha(wordmarkAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "VELVET",
                    color = palette.textPrimary,
                    fontSize = 24.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 9.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(0.6.dp)
                            .background(palette.accent.copy(alpha = 0.65f)),
                    )
                    Text(
                        text = "╪  VLV · 23  ╪",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.2.sp,
                    )
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(0.6.dp)
                            .background(palette.accent.copy(alpha = 0.65f)),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawAnimatedSigilLayer(
    offsetX: Float,
    boneColor: Color,
    accentColor: Color,
    spineP: Float,
    bar1P: Float,
    bar2P: Float,
    bar3P: Float,
    sealP: Float,
    vP: Float,
    nexusA: Float,
) {
    val cx = size.width * 0.5f + offsetX
    val cy = size.height * 0.5f
    val unit = minOf(size.width, size.height) * 0.72f

    val sealRadius = unit * 0.43f
    val hairline = 1.15.dp.toPx()
    val spineWidth = 2.7.dp.toPx()
    val barWidth = 2.2.dp.toPx()
    val vWidth = 3.1.dp.toPx()

    val spineTop = cy - unit * 0.45f
    val spineBottom = cy + unit * 0.45f
    val bar1Y = cy - unit * 0.31f
    val bar2Y = cy - unit * 0.14f
    val bar3Y = cy + unit * 0.04f
    val vTopY = cy - unit * 0.23f
    val vApexY = cy + unit * 0.37f
    val vHalf = unit * 0.33f

    // 1. Fractured ritual seal circle (two opposing arcs)
    if (sealP > 0.01f) {
        val topLeft = Offset(cx - sealRadius, cy - sealRadius)
        val arcSize = Size(sealRadius * 2f, sealRadius * 2f)
        drawArc(
            color = boneColor.copy(alpha = 0.34f * sealP),
            startAngle = -68f,
            sweepAngle = 136f * sealP,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = hairline, cap = StrokeCap.Butt),
        )
        drawArc(
            color = boneColor.copy(alpha = 0.34f * sealP),
            startAngle = 112f,
            sweepAngle = 136f * sealP,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = hairline, cap = StrokeCap.Butt),
        )
    }

    // 2. Vertical ritual spine slashing down
    if (spineP > 0.01f) {
        val currentEnd = spineTop + (spineBottom - spineTop) * spineP
        drawLine(
            color = boneColor,
            start = Offset(cx, spineTop),
            end = Offset(cx, currentEnd),
            strokeWidth = spineWidth,
            cap = StrokeCap.Square,
        )
    }

    // 3. Triple occult crossbars snapping outward from spine
    if (bar1P > 0.01f) {
        val half = unit * 0.15f * bar1P
        drawLine(boneColor, Offset(cx - half, bar1Y), Offset(cx + half, bar1Y), barWidth, StrokeCap.Square)
    }
    if (bar2P > 0.01f) {
        val half = unit * 0.30f * bar2P
        drawLine(boneColor, Offset(cx - half, bar2Y), Offset(cx + half, bar2Y), barWidth * 1.1f, StrokeCap.Square)
    }
    if (bar3P > 0.01f) {
        val half = unit * 0.17f * bar3P
        drawLine(accentColor, Offset(cx - half, bar3Y), Offset(cx + half, bar3Y), barWidth, StrokeCap.Square)
    }

    // 4. Twin angular Velvet V chevrons + woodcut upper serifs
    if (vP > 0.01f) {
        val leftArm = Path().apply {
            moveTo(cx - vHalf, vTopY)
            lineTo(cx, vApexY)
        }
        val rightArm = Path().apply {
            moveTo(cx + vHalf, vTopY)
            lineTo(cx, vApexY)
        }
        val seg = Path()
        val pm = PathMeasure()
        pm.setPath(leftArm, false)
        pm.getSegment(0f, pm.length * vP, seg, true)
        drawPath(seg, boneColor, style = Stroke(vWidth, cap = StrokeCap.Square, join = StrokeJoin.Miter))

        seg.reset()
        pm.setPath(rightArm, false)
        pm.getSegment(0f, pm.length * vP, seg, true)
        drawPath(seg, boneColor, style = Stroke(vWidth, cap = StrokeCap.Square, join = StrokeJoin.Miter))

        val serifHalf = unit * 0.055f * vP
        drawLine(boneColor, Offset(cx - vHalf - serifHalf, vTopY), Offset(cx - vHalf + serifHalf, vTopY), barWidth * 0.85f, StrokeCap.Square)
        drawLine(boneColor, Offset(cx + vHalf - serifHalf, vTopY), Offset(cx + vHalf + serifHalf, vTopY), barWidth * 0.85f, StrokeCap.Square)
    }

    // 5. Hollow ritual diamond nexus + lower spearhead barb
    if (nexusA > 0.01f) {
        val d = unit * 0.082f
        val diamond = Path().apply {
            moveTo(cx, bar2Y - d)
            lineTo(cx + d, bar2Y)
            lineTo(cx, bar2Y + d)
            lineTo(cx - d, bar2Y)
            close()
        }
        drawPath(diamond, Color.Black.copy(alpha = nexusA))
        drawPath(diamond, accentColor.copy(alpha = nexusA), style = Stroke(barWidth * 0.78f, join = StrokeJoin.Miter))

        val core = unit * 0.022f
        val inner = Path().apply {
            moveTo(cx, bar2Y - core)
            lineTo(cx + core, bar2Y)
            lineTo(cx, bar2Y + core)
            lineTo(cx - core, bar2Y)
            close()
        }
        drawPath(inner, boneColor.copy(alpha = nexusA))

        val barb = unit * 0.044f
        val barbPath = Path().apply {
            moveTo(cx, spineBottom - barb)
            lineTo(cx + barb * 0.75f, spineBottom)
            lineTo(cx, spineBottom + barb)
            lineTo(cx - barb * 0.75f, spineBottom)
            close()
        }
        drawPath(barbPath, accentColor.copy(alpha = nexusA))
    }
}
