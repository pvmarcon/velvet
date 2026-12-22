package com.velvet.app.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.ui.components.VelvetEmblem
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VelvetSplashScreen(
    onFinished: () -> Unit,
) {
    val palette = VelvetColors.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    val logoScale = remember { Animatable(0.92f) }
    val logoAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val lineProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        delay(180)
        launch {
            wordmarkAlpha.animateTo(1f, tween(340))
        }
        launch {
            lineProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        delay(620)
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            VelvetEmblem(
                size = 76.dp,
                animatedGlow = false,
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Velvet",
                color = palette.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                modifier = Modifier.alpha(wordmarkAlpha.value),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp * lineProgress.value)
                        .height(2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent),
                )
            }
        }
    }
}
