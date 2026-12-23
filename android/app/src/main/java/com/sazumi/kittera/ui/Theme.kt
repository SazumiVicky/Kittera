package com.sazumi.kittera.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sazumi.kittera.R

val sazumi_ink = Color(0xFF08080B)
val sazumi_raised = Color(0x14FFFFFF)
val sazumi_line = Color(0x24FFFFFF)
val sazumi_text = Color(0xFFF5F1EA)
val sazumi_muted = Color(0xFFBDB8C2)
val sazumi_ginger = Color(0xFFFF9F45)

private fun variable(sazumi_file: Int, sazumi_weight: FontWeight) = Font(
    resId = sazumi_file,
    weight = sazumi_weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(sazumi_weight.weight))
)

private val sazumi_display = FontFamily(
    variable(R.font.bricolage, FontWeight.Bold)
)

private val sazumi_body = FontFamily(
    variable(R.font.instrument_sans, FontWeight.Normal),
    variable(R.font.instrument_sans, FontWeight.Medium),
    variable(R.font.instrument_sans, FontWeight.SemiBold)
)

private fun display(sazumi_size: Int, sazumi_height: Int) = TextStyle(
    fontFamily = sazumi_display,
    fontSize = sazumi_size.sp,
    lineHeight = sazumi_height.sp,
    letterSpacing = (-0.02).em,
    fontWeight = FontWeight.Bold,
    lineBreak = LineBreak.Heading,
    fontFeatureSettings = "tnum"
)

private fun body(sazumi_size: Int, sazumi_height: Int, sazumi_weight: FontWeight) = TextStyle(
    fontFamily = sazumi_body,
    fontSize = sazumi_size.sp,
    lineHeight = sazumi_height.sp,
    fontWeight = sazumi_weight
)

private val sazumi_typography = Typography(
    displayLarge = display(88, 88),
    displayMedium = display(60, 64),
    displaySmall = display(40, 44),
    headlineMedium = display(32, 36),
    titleLarge = display(22, 28),
    titleMedium = body(16, 24, FontWeight.SemiBold),
    bodyLarge = body(16, 24, FontWeight.Normal),
    bodyMedium = body(14, 20, FontWeight.Normal),
    labelLarge = body(17, 24, FontWeight.SemiBold),
    labelMedium = body(12, 16, FontWeight.Medium)
)

private val sazumi_colors = darkColorScheme(
    primary = sazumi_text,
    onPrimary = sazumi_ink,
    secondary = sazumi_ginger,
    onSecondary = sazumi_ink,
    background = sazumi_ink,
    onBackground = sazumi_text,
    surface = sazumi_ink,
    onSurface = sazumi_text,
    surfaceVariant = sazumi_raised,
    onSurfaceVariant = sazumi_muted,
    outline = sazumi_line
)

@Composable
fun KitteraTheme(sazumi_content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = sazumi_colors,
        typography = sazumi_typography,
        content = sazumi_content
    )
}
