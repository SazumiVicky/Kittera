package com.sazumi.kittera.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val sazumi_glass_shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
private val sazumi_glass_tint = Color(red = 24, green = 24, blue = 26, alpha = 184)
private val sazumi_glass_solid = Color(red = 24, green = 24, blue = 26, alpha = 240)
private val sazumi_glass_edge = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.34f),
    0.16f to Color.White.copy(alpha = 0.15f),
    0.85f to Color.White.copy(alpha = 0f)
)

class GlassBackdrop(val sazumi_layer: GraphicsLayer) {
    var sazumi_origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val sazumi_layer = rememberGraphicsLayer()
    return remember(sazumi_layer) { GlassBackdrop(sazumi_layer) }
}

fun Modifier.glassSource(sazumi_backdrop: GlassBackdrop): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this
        .onGloballyPositioned { sazumi_backdrop.sazumi_origin = it.positionInWindow() }
        .drawWithContent {
            sazumi_backdrop.sazumi_layer.record { this@drawWithContent.drawContent() }
            drawLayer(sazumi_backdrop.sazumi_layer)
        }
}

@Composable
private fun rememberGlassEffect(): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val sazumi_radius = with(LocalDensity.current) { 28.dp.toPx() }
    return remember(sazumi_radius) {
        val sazumi_matrix = ColorMatrix().apply { setSaturation(1.7f) }
        AndroidRenderEffect.createBlurEffect(
            sazumi_radius,
            sazumi_radius,
            AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(sazumi_matrix)),
            Shader.TileMode.CLAMP
        ).asComposeRenderEffect()
    }
}

@Composable
fun Modifier.glass(sazumi_backdrop: GlassBackdrop, sazumi_blurred: Boolean): Modifier {
    val sazumi_effect = rememberGlassEffect()
    val sazumi_layer = rememberGraphicsLayer()
    var sazumi_origin by remember { mutableStateOf(Offset.Zero) }
    val sazumi_surface = if (sazumi_effect != null && sazumi_blurred) {
        Modifier
            .onGloballyPositioned { sazumi_origin = it.positionInWindow() }
            .clip(sazumi_glass_shape)
            .drawBehind {
                val sazumi_shift = sazumi_backdrop.sazumi_origin - sazumi_origin
                sazumi_layer.renderEffect = sazumi_effect
                sazumi_layer.record {
                    drawRect(sazumi_ink)
                    translate(sazumi_shift.x, sazumi_shift.y) { drawLayer(sazumi_backdrop.sazumi_layer) }
                }
                drawLayer(sazumi_layer)
                drawRect(sazumi_glass_tint)
                drawGlow()
            }
    } else {
        Modifier
            .clip(sazumi_glass_shape)
            .drawBehind {
                drawRect(sazumi_glass_solid)
                drawGlow()
            }
    }
    return this.then(sazumi_surface).border(1.dp, sazumi_glass_edge, sazumi_glass_shape)
}

private fun DrawScope.drawGlow() {
    val sazumi_height = 12.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
            startY = 0f,
            endY = sazumi_height
        ),
        size = Size(size.width, sazumi_height)
    )
}

@Composable
fun BoxScope.GlassSheet(
    sazumi_visible: Boolean,
    sazumi_backdrop: GlassBackdrop,
    sazumi_blurred: Boolean,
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
                .glass(sazumi_backdrop, sazumi_blurred)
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
