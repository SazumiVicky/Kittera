package com.sazumi.kittera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.random.Random
import kotlinx.coroutines.delay

enum class Cat(
    val sazumi_sky: Color,
    val sazumi_ground: Color,
    val sazumi_fur: Color,
    val sazumi_shade: Color,
    val sazumi_left_eye: Color,
    val sazumi_right_eye: Color,
    val sazumi_nose: Color
) {
    Oyen(
        Color(0xFF2F6F78), Color(0xFF12333F), Color(0xFFFFBE73), Color(0xFFF5854A),
        Color(0xFF1E1F24), Color(0xFF1E1F24), Color(0xFF7A2E1C)
    ),
    Hitam(
        Color(0xFFFFBE73), Color(0xFFEE6C4A), Color(0xFF34353F), Color(0xFF17181D),
        Color(0xFFFFD25E), Color(0xFFFFD25E), Color(0xFFF59A93)
    ),
    Siam(
        Color(0xFF8FB7D9), Color(0xFF3F5F94), Color(0xFFFFF8EC), Color(0xFFF3DEC2),
        Color(0xFF5AA9E6), Color(0xFF5AA9E6), Color(0xFF241816)
    ),
    Putih(
        Color(0xFF4C5FA8), Color(0xFF1E1B3F), Color(0xFFFFFFFF), Color(0xFFE3E6F7),
        Color(0xFF4FA8E8), Color(0xFFF5AE3D), Color(0xFFF08C8C)
    )
}

private var sazumi_last_cat: Cat? = null

fun nextCat(): Cat {
    val sazumi_cat = Cat.entries.filter { it != sazumi_last_cat }.random()
    sazumi_last_cat = sazumi_cat
    return sazumi_cat
}

val sazumi_icon_shape = RoundedCornerShape(23)

private val sazumi_pupil = Color(0xFF17181D)

private fun path(sazumi_data: String): Path = PathParser().parsePathString(sazumi_data).toPath()

private val sazumi_head = path(
    "M126 122L206 170Q256 158 306 170L386 122L398 262C398 346 336 392 256 392C176 392 114 346 114 262Z"
)
private val sazumi_nose_shape = path("M244 312L268 312L256 325Z")
private val sazumi_siam_ears = path("M126 122L206 170L119 206ZM386 122L306 170L393 206Z")
private val sazumi_inner_ears = path("M140 146L182 172L136 196ZM372 146L330 172L376 196Z")
private val sazumi_stripes = path(
    "M256 172L256 216M220 178L220 204M292 178L292 204M108 284L142 288M112 318L144 314M404 284L370 288M400 318L368 314"
)

private fun DrawScope.drawSolid(sazumi_shape: Path, sazumi_brush: Brush, sazumi_edge: Float) {
    drawPath(sazumi_shape, sazumi_brush)
    drawPath(sazumi_shape, sazumi_brush, style = Stroke(sazumi_edge, join = StrokeJoin.Round))
}

private fun DrawScope.drawSolid(sazumi_shape: Path, sazumi_color: Color, sazumi_edge: Float) {
    drawPath(sazumi_shape, sazumi_color)
    drawPath(sazumi_shape, sazumi_color, style = Stroke(sazumi_edge, join = StrokeJoin.Round))
}

fun DrawScope.drawCat(
    sazumi_cat: Cat,
    sazumi_center: Offset,
    sazumi_unit: Float,
    sazumi_angle: Float,
    sazumi_open: Float,
    sazumi_look: Offset = Offset.Zero
) {
    withTransform({
        translate(sazumi_center.x, sazumi_center.y)
        rotate(sazumi_angle, Offset.Zero)
        scale(sazumi_unit, sazumi_unit, Offset.Zero)
        translate(-256f, -257f)
    }) {
        val sazumi_coat = Brush.verticalGradient(
            listOf(sazumi_cat.sazumi_fur, sazumi_cat.sazumi_shade),
            startY = 100f,
            endY = 420f
        )
        drawSolid(sazumi_head, sazumi_coat, 28f)
        when (sazumi_cat) {
            Cat.Oyen -> drawPath(
                sazumi_stripes,
                Color(0xFFC9552A),
                style = Stroke(15f, cap = StrokeCap.Round)
            )

            Cat.Siam -> {
                drawSolid(sazumi_siam_ears, Color(0xFF5A3F38), 28f)
                drawOval(Color(0xFF8A6455), Offset(214f, 286f), Size(84f, 64f))
            }

            Cat.Putih -> drawSolid(sazumi_inner_ears, Color(0xFFF7B2AE), 12f)
            Cat.Hitam -> Unit
        }
        drawEye(sazumi_cat, 190f, sazumi_cat.sazumi_left_eye, sazumi_open, sazumi_look)
        drawEye(sazumi_cat, 322f, sazumi_cat.sazumi_right_eye, sazumi_open, sazumi_look)
        drawSolid(sazumi_nose_shape, sazumi_cat.sazumi_nose, 8f)
    }
}

private fun DrawScope.drawEye(
    sazumi_cat: Cat,
    sazumi_x: Float,
    sazumi_iris: Color,
    sazumi_open: Float,
    sazumi_look: Offset
) {
    val sazumi_middle = Offset(sazumi_x, 264f)
    scale(1f, sazumi_open, sazumi_middle) {
        drawCircle(sazumi_iris, 33f, sazumi_middle)
        when (sazumi_cat) {
            Cat.Oyen -> Unit
            Cat.Hitam -> drawOval(
                sazumi_pupil,
                sazumi_middle + sazumi_look * 12f - Offset(10f, 25f),
                Size(20f, 50f)
            )

            else -> drawCircle(sazumi_pupil, 19f, sazumi_middle + sazumi_look * 11f)
        }
        drawCircle(Color.White, 9f, sazumi_middle + Offset(-11f, -13f) + sazumi_look * 7f)
    }
}

@Composable
fun CatIcon(sazumi_cat: Cat, sazumi_modifier: Modifier) {
    val sazumi_open = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1800, 4200))
            sazumi_open.animateTo(0.06f, tween(90))
            sazumi_open.animateTo(1f, tween(170))
        }
    }
    Canvas(
        sazumi_modifier
            .clip(sazumi_icon_shape)
            .rim(sazumi_icon_shape)
    ) {
        val sazumi_scale = size.minDimension / 512f
        drawRect(
            Brush.linearGradient(
                listOf(sazumi_cat.sazumi_sky, sazumi_cat.sazumi_ground),
                start = Offset(80f, 0f) * sazumi_scale,
                end = Offset(432f, 512f) * sazumi_scale
            )
        )
        drawCat(
            sazumi_cat,
            Offset(352f, 366f) * sazumi_scale,
            1.2f * sazumi_scale,
            -32f,
            sazumi_open.value
        )
    }
}
