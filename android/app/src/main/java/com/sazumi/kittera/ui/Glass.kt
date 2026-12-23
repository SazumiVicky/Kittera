package com.sazumi.kittera.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val sazumi_glass_radius = 34.dp
private val sazumi_floating_shape = RoundedCornerShape(sazumi_glass_radius)
private val sazumi_glass_shape = RoundedCornerShape(topStart = sazumi_glass_radius, topEnd = sazumi_glass_radius)

@Composable
fun Modifier.glass(sazumi_floating: Boolean = false): Modifier {
    var sazumi_origin by remember { mutableStateOf(Offset.Zero) }
    var sazumi_window by remember { mutableStateOf(Size.Zero) }
    return this
        .onGloballyPositioned {
            sazumi_origin = it.positionInRoot()
            sazumi_window = it.findRootCoordinates().size.toSize()
        }
        .clip(if (sazumi_floating) sazumi_floating_shape else sazumi_glass_shape)
        .drawWithCache {
            val sazumi_glows = auroraGlows(sazumi_window)
            val sazumi_line_width = 1.25.dp.toPx()
            val sazumi_radius = sazumi_glass_radius.toPx()
            val sazumi_edge = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.55f),
                0.4f to Color.White.copy(alpha = 0.32f),
                1f to Color.White.copy(alpha = 0.06f),
                startY = 0f,
                endY = sazumi_radius * 2
            )
            val sazumi_extra = if (sazumi_floating) -sazumi_line_width else sazumi_radius
            onDrawBehind {
                drawRect(sazumi_ink)
                translate(-sazumi_origin.x, -sazumi_origin.y) {
                    sazumi_glows.forEach { drawRect(it, size = sazumi_window) }
                }
                drawRect(Color.White.copy(alpha = 0.05f))
                drawRoundRect(
                    brush = sazumi_edge,
                    topLeft = Offset(sazumi_line_width / 2, sazumi_line_width / 2),
                    size = Size(size.width - sazumi_line_width, size.height + sazumi_extra),
                    cornerRadius = CornerRadius(sazumi_radius - sazumi_line_width / 2),
                    style = Stroke(sazumi_line_width)
                )
            }
        }
}

@Composable
fun BoxScope.GlassSheet(
    sazumi_visible: Boolean,
    sazumi_on_close: () -> Unit,
    sazumi_content: @Composable ColumnScope.() -> Unit
) {
    val sazumi_drag = remember { Animatable(0f) }
    val sazumi_scope = rememberCoroutineScope()
    val sazumi_limit = with(LocalDensity.current) { 96.dp.toPx() }

    LaunchedEffect(sazumi_visible) {
        if (sazumi_visible) sazumi_drag.snapTo(0f)
    }
    BackHandler(enabled = sazumi_visible, onBack = sazumi_on_close)

    AnimatedVisibility(
        visible = sazumi_visible,
        enter = fadeIn(tween(300)),
        exit = fadeOut(tween(250))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = "Close",
                    onClick = sazumi_on_close
                )
        )
    }

    AnimatedVisibility(
        visible = sazumi_visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(dampingRatio = 0.86f, stiffness = 320f)) { it },
        exit = slideOutVertically(tween(280)) { it }
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .offset { IntOffset(0, sazumi_drag.value.roundToInt()) }
                .glass()
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { sazumi_distance ->
                        sazumi_scope.launch {
                            sazumi_drag.snapTo((sazumi_drag.value + sazumi_distance).coerceAtLeast(0f))
                        }
                    },
                    onDragStopped = { sazumi_speed ->
                        if (sazumi_drag.value > sazumi_limit || sazumi_speed > 1600f) {
                            sazumi_on_close()
                        } else {
                            sazumi_drag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f))
                        }
                    }
                )
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
            )
            sazumi_content()
        }
    }
}
