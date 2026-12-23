package com.sazumi.kittera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val sazumi_blocks = 24

@Composable
fun HeroScene(sazumi_modifier: Modifier) {
    val sazumi_split = remember { Animatable(0.92f) }
    val sazumi_scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        delay(350)
        sazumi_split.animateTo(0.22f, tween(1300, easing = sazumi_ease))
        sazumi_split.animateTo(0.48f, tween(1100, easing = sazumi_ease))
    }
    Box(
        sazumi_modifier
            .clip(RoundedCornerShape(28.dp))
            .rim(RoundedCornerShape(28.dp))
            .clearAndSetSemantics { contentDescription = "Comparison of a compressed and an original photo" }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { sazumi_change, _ ->
                    val sazumi_target = (sazumi_change.position.x / size.width).coerceIn(0.06f, 0.94f)
                    sazumi_scope.launch { sazumi_split.snapTo(sazumi_target) }
                }
            }
            .drawWithCache {
                val sazumi_rows = (sazumi_blocks * size.height / maxOf(size.width, 1f)).roundToInt().coerceAtLeast(1)
                val sazumi_small = ImageBitmap(sazumi_blocks, sazumi_rows)
                CanvasDrawScope().draw(
                    Density(1f),
                    LayoutDirection.Ltr,
                    Canvas(sazumi_small),
                    Size(sazumi_blocks.toFloat(), sazumi_rows.toFloat())
                ) { drawDusk() }
                val sazumi_target = IntSize(size.width.roundToInt(), size.height.roundToInt())
                onDrawBehind {
                    val sazumi_x = size.width * sazumi_split.value
                    drawImage(sazumi_small, dstSize = sazumi_target, filterQuality = FilterQuality.None)
                    clipRect(left = sazumi_x) { drawDusk() }
                    drawLine(
                        color = sazumi_text,
                        start = Offset(sazumi_x, 0f),
                        end = Offset(sazumi_x, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawCircle(sazumi_text, 14.dp.toPx(), Offset(sazumi_x, size.height / 2))
                    drawCircle(sazumi_ink, 3.dp.toPx(), Offset(sazumi_x, size.height / 2))
                }
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                "Compressed",
                style = MaterialTheme.typography.labelMedium,
                color = sazumi_text,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                "Original",
                style = MaterialTheme.typography.labelMedium,
                color = sazumi_text,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

private fun DrawScope.drawDusk() {
    val sazumi_w = size.width
    val sazumi_h = size.height
    val sazumi_side = size.minDimension
    drawRect(
        Brush.verticalGradient(
            0f to Color(0xFF20232B),
            0.4f to Color(0xFF45424A),
            0.7f to Color(0xFF94705A),
            1f to Color(0xFFD3A078)
        )
    )
    drawCircle(Color(0xFFF3DFC2), sazumi_side * 0.14f, Offset(sazumi_w * 0.7f, sazumi_h * 0.42f))

    val sazumi_hills = Path().apply {
        moveTo(0f, sazumi_h * 0.72f)
        cubicTo(sazumi_w * 0.25f, sazumi_h * 0.56f, sazumi_w * 0.45f, sazumi_h * 0.8f, sazumi_w * 0.62f, sazumi_h * 0.7f)
        cubicTo(sazumi_w * 0.78f, sazumi_h * 0.6f, sazumi_w * 0.9f, sazumi_h * 0.64f, sazumi_w, sazumi_h * 0.7f)
        lineTo(sazumi_w, sazumi_h)
        lineTo(0f, sazumi_h)
        close()
    }
    drawPath(sazumi_hills, Color(0xFF33303A))

    val sazumi_unit = sazumi_side * 0.44f / 40f
    val sazumi_left = sazumi_w * 0.34f - 20f * sazumi_unit
    val sazumi_top = sazumi_h * 0.46f
    fun x(sazumi_value: Float) = sazumi_left + sazumi_value * sazumi_unit
    fun y(sazumi_value: Float) = sazumi_top + sazumi_value * sazumi_unit
    val sazumi_cat = Path().apply {
        moveTo(x(0f), y(0f))
        lineTo(x(14f), y(9f))
        lineTo(x(26f), y(9f))
        lineTo(x(40f), y(0f))
        lineTo(x(40f), y(20f))
        cubicTo(x(40f), y(29f), x(36f), y(34f), x(32f), y(37f))
        cubicTo(x(47f), y(44f), x(54f), y(60f), x(54f), y(140f))
        lineTo(x(-14f), y(140f))
        cubicTo(x(-14f), y(60f), x(-7f), y(44f), x(8f), y(37f))
        cubicTo(x(4f), y(34f), x(0f), y(29f), x(0f), y(20f))
        close()
    }
    drawPath(sazumi_cat, sazumi_ink)
}
