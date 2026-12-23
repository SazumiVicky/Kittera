package com.sazumi.kittera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val sazumi_blocks = 26

@Composable
fun HeroScene(sazumi_modifier: Modifier) {
    var sazumi_cat by remember { mutableStateOf(nextCat()) }
    var sazumi_before by remember { mutableStateOf(sazumi_cat) }
    val sazumi_split = remember { Animatable(0.94f) }
    val sazumi_rise = remember { Animatable(0f) }
    val sazumi_fade = remember { Animatable(1f) }
    val sazumi_eyes = remember { Animatable(1f) }
    val sazumi_glance = remember { Animatable(0f) }
    val sazumi_tilt = remember { Animatable(0f) }
    val sazumi_scope = rememberCoroutineScope()
    val sazumi_swap: () -> Unit = {
        if (!sazumi_rise.isRunning) {
            sazumi_scope.launch {
                sazumi_rise.animateTo(0f, tween(240, easing = FastOutLinearInEasing))
                sazumi_before = sazumi_cat
                sazumi_fade.snapTo(0f)
                sazumi_cat = nextCat()
                launch { sazumi_fade.animateTo(1f, tween(600)) }
                sazumi_rise.animateTo(1f, sazumi_bounce)
            }
        }
    }
    LaunchedEffect(Unit) {
        delay(250)
        launch { sazumi_rise.animateTo(1f, sazumi_bounce) }
        sazumi_split.animateTo(0.16f, tween(1300, easing = sazumi_ease))
        sazumi_split.animateTo(0.44f, tween(1100, easing = sazumi_ease))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1600, 3000))
            when (Random.nextInt(4)) {
                0 -> {
                    sazumi_glance.animateTo(if (Random.nextBoolean()) 1f else -1f, tween(320, easing = sazumi_ease))
                    delay(700)
                    sazumi_glance.animateTo(0f, tween(420, easing = sazumi_ease))
                }

                1 -> {
                    sazumi_tilt.animateTo(if (Random.nextBoolean()) 9f else -9f, spring(0.5f, 160f))
                    delay(500)
                    sazumi_tilt.animateTo(0f, spring(0.5f, 160f))
                }

                else -> repeat(Random.nextInt(1, 3)) {
                    sazumi_eyes.animateTo(0.06f, tween(90))
                    sazumi_eyes.animateTo(1f, tween(170))
                }
            }
        }
    }
    Box(
        sazumi_modifier
            .clip(RoundedCornerShape(28.dp))
            .rim(RoundedCornerShape(28.dp))
            .clearAndSetSemantics {
                contentDescription = "Comparison of a compressed and an original photo"
                onClick("Show another cat") {
                    sazumi_swap()
                    true
                }
            }
            .pointerInput(Unit) { detectTapGestures { sazumi_swap() } }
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
                val sazumi_small = ImageBitmap(sazumi_blocks, sazumi_rows)
                val sazumi_canvas = Canvas(sazumi_small)
                val sazumi_painter = CanvasDrawScope()
                onDrawBehind {
                    val sazumi_x = size.width * sazumi_split.value
                    val sazumi_side = ((sazumi_split.value - 0.62f) * 2f + sazumi_glance.value).coerceIn(-1f, 1f)
                    val sazumi_scene: DrawScope.() -> Unit = {
                        drawScene(
                            sazumi_cat,
                            sazumi_before,
                            sazumi_fade.value,
                            sazumi_rise.value,
                            sazumi_tilt.value,
                            sazumi_eyes.value,
                            Offset(0.85f, 0.53f) * sazumi_side
                        )
                    }
                    sazumi_painter.draw(
                        Density(1f),
                        LayoutDirection.Ltr,
                        sazumi_canvas,
                        Size(sazumi_blocks.toFloat(), sazumi_rows.toFloat()),
                        sazumi_scene
                    )
                    drawImage(sazumi_small, dstSize = sazumi_full, filterQuality = FilterQuality.None)
                    clipRect(left = sazumi_x) { sazumi_scene() }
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

private val sazumi_bounce = spring<Float>(dampingRatio = 0.58f, stiffness = 170f)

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

private val sazumi_stars = listOf(
    Offset(0.1f, 0.3f),
    Offset(0.2f, 0.52f),
    Offset(0.42f, 0.2f),
    Offset(0.55f, 0.34f),
    Offset(0.72f, 0.22f),
    Offset(0.9f, 0.3f)
)

private fun DrawScope.drawScene(
    sazumi_cat: Cat,
    sazumi_before: Cat,
    sazumi_fade: Float,
    sazumi_rise: Float,
    sazumi_tilt: Float,
    sazumi_open: Float,
    sazumi_look: Offset
) {
    val sazumi_side = size.minDimension
    val sazumi_ground = lerp(sazumi_before.sazumi_ground, sazumi_cat.sazumi_ground, sazumi_fade)
    drawRect(
        Brush.linearGradient(
            listOf(lerp(sazumi_before.sazumi_sky, sazumi_cat.sazumi_sky, sazumi_fade), sazumi_ground),
            start = Offset(size.width * 0.16f, 0f),
            end = Offset(size.width * 0.84f, size.height)
        )
    )
    sazumi_stars.forEach { sazumi_star ->
        drawCircle(
            color = Color.White,
            radius = sazumi_side * 0.008f,
            center = Offset(size.width * sazumi_star.x, size.height * sazumi_star.y),
            alpha = 0.7f
        )
    }
    drawCircle(Color(0xFFFFF3DD), sazumi_side * 0.11f, Offset(size.width * 0.24f, size.height * 0.38f))
    drawHill(0.7f, 0.56f, 0.74f, lerp(sazumi_ground, Color.Black, 0.16f))
    drawHill(0.88f, 0.74f, 0.9f, lerp(sazumi_ground, Color.Black, 0.36f))

    val sazumi_hidden = 1f - sazumi_rise
    val sazumi_center = Offset(
        size.width - sazumi_side * (0.34f - sazumi_hidden * 0.45f),
        size.height - sazumi_side * (0.3f - sazumi_hidden * 0.75f)
    )
    drawCircle(
        color = lerp(sazumi_cat.sazumi_shade, Color.Black, 0.1f),
        radius = sazumi_side * 0.36f,
        center = sazumi_center + Offset(sazumi_side * 0.2f, sazumi_side * 0.36f)
    )
    drawCat(sazumi_cat, sazumi_center, sazumi_side * 1.1f / 512f, -32f + sazumi_tilt, sazumi_open, sazumi_look)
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
