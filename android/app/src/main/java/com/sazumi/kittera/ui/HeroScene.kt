package com.sazumi.kittera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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
private val sazumi_navy = Color(0xFF1F2942)

@Composable
fun HeroScene(sazumi_modifier: Modifier) {
    val sazumi_split = remember { Animatable(0.92f) }
    val sazumi_eyes = remember { Animatable(1f) }
    val sazumi_scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        delay(350)
        sazumi_split.animateTo(0.2f, tween(1300, easing = sazumi_ease))
        sazumi_split.animateTo(0.42f, tween(1100, easing = sazumi_ease))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3200)
            sazumi_eyes.animateTo(0.08f, tween(90))
            sazumi_eyes.animateTo(1f, tween(160))
        }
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
                val sazumi_full = IntSize(
                    size.width.roundToInt().coerceAtLeast(1),
                    size.height.roundToInt().coerceAtLeast(1)
                )
                val sazumi_rows = (sazumi_blocks * sazumi_full.height / sazumi_full.width).coerceAtLeast(1)
                val sazumi_small = paint(IntSize(sazumi_blocks, sazumi_rows)) {
                    drawDusk()
                    drawEyes(0f, 1f)
                }
                val sazumi_sharp = paint(sazumi_full) { drawDusk() }
                onDrawBehind {
                    val sazumi_x = size.width * sazumi_split.value
                    drawImage(sazumi_small, dstSize = sazumi_full, filterQuality = FilterQuality.None)
                    clipRect(left = sazumi_x) {
                        drawImage(sazumi_sharp)
                        drawEyes(((sazumi_split.value - 0.64f) * 3f).coerceIn(-1f, 1f), sazumi_eyes.value)
                    }
                    drawHandle(sazumi_x)
                }
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            SceneLabel("Compressed", Modifier.align(Alignment.TopStart))
            SceneLabel("Original", Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun SceneLabel(sazumi_label: String, sazumi_modifier: Modifier) {
    Text(
        text = sazumi_label,
        style = MaterialTheme.typography.labelMedium,
        color = sazumi_text,
        modifier = sazumi_modifier
            .background(sazumi_ink.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

private fun paint(sazumi_size: IntSize, sazumi_draw: DrawScope.() -> Unit): ImageBitmap {
    val sazumi_image = ImageBitmap(sazumi_size.width, sazumi_size.height)
    CanvasDrawScope().draw(
        Density(1f),
        LayoutDirection.Ltr,
        Canvas(sazumi_image),
        Size(sazumi_size.width.toFloat(), sazumi_size.height.toFloat()),
        sazumi_draw
    )
    return sazumi_image
}

private fun DrawScope.drawHandle(sazumi_x: Float) {
    val sazumi_middle = size.height / 2
    val sazumi_arm = 4.dp.toPx()
    val sazumi_gap = 4.dp.toPx()
    drawLine(sazumi_text, Offset(sazumi_x, 0f), Offset(sazumi_x, size.height), 2.dp.toPx())
    drawCircle(sazumi_text, 18.dp.toPx(), Offset(sazumi_x, sazumi_middle))
    for (sazumi_side in listOf(-1f, 1f)) {
        val sazumi_tip = Offset(sazumi_x + sazumi_side * (sazumi_gap + sazumi_arm), sazumi_middle)
        for (sazumi_turn in listOf(-1f, 1f)) {
            drawLine(
                color = sazumi_ink,
                start = sazumi_tip,
                end = Offset(sazumi_x + sazumi_side * sazumi_gap, sazumi_middle + sazumi_turn * sazumi_arm),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.onCat(sazumi_draw: DrawScope.() -> Unit) {
    val sazumi_unit = size.minDimension * 0.4f / 212f
    translate(size.width * 0.66f - 256f * sazumi_unit, size.height * 0.62f - 259f * sazumi_unit) {
        scale(sazumi_unit, sazumi_unit, Offset.Zero) { sazumi_draw() }
    }
}

private fun DrawScope.drawEyes(sazumi_look: Float, sazumi_open: Float) = onCat {
    val sazumi_tall = 19f * sazumi_open
    for (sazumi_eye in listOf(214f, 298f)) {
        drawOval(
            color = sazumi_navy,
            topLeft = Offset(sazumi_eye - 13f + sazumi_look * 9f, 264f - sazumi_tall),
            size = Size(26f, sazumi_tall * 2)
        )
    }
}

private fun DrawScope.drawDusk() {
    val sazumi_w = size.width
    val sazumi_h = size.height
    drawRect(
        Brush.verticalGradient(
            0f to Color(0xFF14172E),
            0.38f to Color(0xFF3A2F6E),
            0.68f to Color(0xFF93457F),
            1f to Color(0xFFF0A27C)
        )
    )
    drawCircle(Color(0xFFFFE9CF), size.minDimension * 0.12f, Offset(sazumi_w * 0.27f, sazumi_h * 0.36f))
    drawHill(0.66f, 0.54f, 0.7f, Color(0xFF4A2F68))
    drawHill(0.84f, 0.72f, 0.86f, Color(0xFF241F44))

    onCat {
        val sazumi_body = Path().apply {
            moveTo(196f, 330f)
            cubicTo(150f, 370f, 130f, 450f, 128f, 900f)
            lineTo(384f, 900f)
            cubicTo(382f, 450f, 362f, 370f, 316f, 330f)
            close()
        }
        val sazumi_head = Path().apply {
            moveTo(168f, 168f)
            lineTo(222f, 200f)
            quadraticTo(256f, 192f, 290f, 200f)
            lineTo(344f, 168f)
            lineTo(352f, 262f)
            cubicTo(352f, 318f, 310f, 350f, 256f, 350f)
            cubicTo(202f, 350f, 160f, 318f, 160f, 262f)
            close()
        }
        val sazumi_nose = Path().apply {
            moveTo(244f, 300f)
            lineTo(268f, 300f)
            lineTo(256f, 316f)
            close()
        }
        val sazumi_fur = Brush.verticalGradient(
            listOf(Color(0xFFFFE3C2), Color(0xFFFFC48F)),
            startY = 158f,
            endY = 360f
        )
        drawPath(sazumi_body, Color(0xFFE9A877))
        drawPath(sazumi_head, sazumi_fur)
        drawPath(sazumi_head, sazumi_fur, style = Stroke(20f, join = StrokeJoin.Round))
        drawPath(sazumi_nose, sazumi_navy)
    }
}

private fun DrawScope.drawHill(sazumi_start: Float, sazumi_rise: Float, sazumi_end: Float, sazumi_color: Color) {
    val sazumi_w = size.width
    val sazumi_h = size.height
    drawPath(
        Path().apply {
            moveTo(0f, sazumi_h * sazumi_start)
            cubicTo(
                sazumi_w * 0.3f, sazumi_h * sazumi_rise,
                sazumi_w * 0.6f, sazumi_h * (sazumi_end + 0.12f),
                sazumi_w, sazumi_h * sazumi_end
            )
            lineTo(sazumi_w, sazumi_h)
            lineTo(0f, sazumi_h)
            close()
        },
        sazumi_color
    )
}
