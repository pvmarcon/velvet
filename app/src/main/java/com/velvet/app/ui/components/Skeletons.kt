package com.velvet.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.velvet.app.ui.theme.VelvetColors

@Composable
fun rememberVelvetShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "velvetShimmer")
    val progress by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFF0E0E13),
            Color(0xFF1F1D2B),
            Color(0xFF0E0E13),
        ),
        start = Offset(progress, 0f),
        end = Offset(progress + 380f, 260f),
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val brush = rememberVelvetShimmerBrush()
    val palette = VelvetColors.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .border(1.dp, palette.glassBorder.copy(alpha = 0.14f), shape),
    )
}

@Composable
fun HomeSkeleton(
    isWide: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Hero skeleton
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(if (isWide) 360.dp else 410.dp),
            shape = RoundedCornerShape(28.dp),
        )

        // Continue watching skeleton row
        SkeletonRowSection(
            cardWidth = 230.dp,
            cardHeight = 132.dp,
            count = 4,
        )

        // Poster shelf skeleton rows
        SkeletonRowSection(
            cardWidth = 132.dp,
            cardHeight = 198.dp,
            count = 6,
        )
        SkeletonRowSection(
            cardWidth = 132.dp,
            cardHeight = 198.dp,
            count = 6,
        )
    }
}

@Composable
fun SkeletonRowSection(
    cardWidth: Dp,
    cardHeight: Dp,
    count: Int = 5,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerBox(
            modifier = Modifier
                .padding(horizontal = 18.dp)
                .width(160.dp)
                .height(18.dp),
            shape = RoundedCornerShape(8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(count) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight),
                        shape = RoundedCornerShape(18.dp),
                    )
                    ShimmerBox(
                        modifier = Modifier
                            .width(cardWidth * 0.72f)
                            .height(12.dp),
                        shape = RoundedCornerShape(6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun PosterGridSkeleton(
    columns: Int = 3,
    rows: Int = 4,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(columns) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.67f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(11.dp),
                            shape = RoundedCornerShape(5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp),
            shape = RoundedCornerShape(24.dp),
        )
        ShimmerBox(
            modifier = Modifier
                .width(220.dp)
                .height(28.dp),
            shape = RoundedCornerShape(10.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShimmerBox(modifier = Modifier.width(120.dp).height(44.dp), shape = RoundedCornerShape(14.dp))
            ShimmerBox(modifier = Modifier.width(120.dp).height(44.dp), shape = RoundedCornerShape(14.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        repeat(3) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(if (it == 2) 0.65f else 1f)
                    .height(14.dp),
                shape = RoundedCornerShape(6.dp),
            )
        }
    }
}
