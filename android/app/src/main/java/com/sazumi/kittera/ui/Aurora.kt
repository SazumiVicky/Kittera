package com.sazumi.kittera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val sazumi_indigo = Color(0xFF36348C)
private val sazumi_orchid = Color(0xFF6E1A7A)
private val sazumi_teal = Color(0xFF0F5560)

private val sazumi_rim = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.34f),
    0.5f to Color.White.copy(alpha = 0.12f),
    1f to Color.White.copy(alpha = 0.08f)
)

private fun glow(sazumi_color: Color, sazumi_center: Offset, sazumi_radius: Float) = Brush.radialGradient(
    0f to sazumi_color,
    0.35f to sazumi_color.copy(alpha = 0.68f),
    0.7f to sazumi_color.copy(alpha = 0.18f),
    1f to sazumi_color.copy(alpha = 0f),
    center = sazumi_center,
    radius = sazumi_radius.coerceAtLeast(1f)
)

fun auroraGlows(sazumi_area: Size): List<Brush> {
    val sazumi_radius = maxOf(sazumi_area.width, sazumi_area.height) * 0.42f
    return listOf(
        glow(sazumi_indigo, Offset(0f, sazumi_area.height * 0.5f), sazumi_radius),
        glow(sazumi_orchid, Offset(sazumi_area.width, sazumi_area.height * 0.58f), sazumi_radius),
        glow(sazumi_teal, Offset(sazumi_area.width * 0.45f, sazumi_area.height), sazumi_radius * 0.8f)
    )
}

@Composable
fun Aurora(sazumi_drift: () -> Float) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = 1.24f
                translationX = size.width * sazumi_drift()
            }
            .drawWithCache {
                val sazumi_glows = auroraGlows(size)
                onDrawBehind {
                    drawRect(sazumi_ink)
                    sazumi_glows.forEach { drawRect(it) }
                }
            }
    )
}

fun Modifier.rim(sazumi_shape: Shape): Modifier = border(1.dp, sazumi_rim, sazumi_shape)

fun Modifier.pane(): Modifier {
    val sazumi_shape = RoundedCornerShape(28.dp)
    return this
        .clip(sazumi_shape)
        .background(sazumi_raised)
        .rim(sazumi_shape)
}
