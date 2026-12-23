package com.sazumi.kittera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

val sazumi_ease = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
fun Modifier.appear(sazumi_order: Int): Modifier {
    val sazumi_shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(sazumi_order * 45L)
        sazumi_shown.animateTo(1f, tween(520, easing = sazumi_ease))
    }
    return this.graphicsLayer {
        alpha = sazumi_shown.value
        translationY = (1f - sazumi_shown.value) * 28.dp.toPx()
    }
}

@Composable
fun Modifier.pressScale(sazumi_source: InteractionSource): Modifier {
    val sazumi_pressed by sazumi_source.collectIsPressedAsState()
    val sazumi_scale = animateFloatAsState(
        targetValue = if (sazumi_pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "press"
    )
    return this.graphicsLayer {
        scaleX = sazumi_scale.value
        scaleY = sazumi_scale.value
    }
}

@Composable
fun Modifier.slidingThumb(
    sazumi_index: Int,
    sazumi_count: Int,
    sazumi_color: Color,
    sazumi_radius: Dp,
    sazumi_vertical: Boolean = false
): Modifier {
    val sazumi_position = animateFloatAsState(
        targetValue = sazumi_index.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "thumb"
    )
    return this.drawBehind {
        if (sazumi_vertical) {
            val sazumi_height = size.height / sazumi_count
            drawRoundRect(
                color = sazumi_color,
                topLeft = Offset(0f, sazumi_position.value * sazumi_height),
                size = Size(size.width, sazumi_height),
                cornerRadius = CornerRadius(sazumi_radius.toPx())
            )
            return@drawBehind
        }
        val sazumi_width = size.width / sazumi_count
        val sazumi_slot = if (layoutDirection == LayoutDirection.Rtl) {
            sazumi_count - 1 - sazumi_position.value
        } else {
            sazumi_position.value
        }
        drawRoundRect(
            color = sazumi_color,
            topLeft = Offset(sazumi_slot * sazumi_width, 0f),
            size = Size(sazumi_width, size.height),
            cornerRadius = CornerRadius(sazumi_radius.toPx())
        )
    }
}
