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
import androidx.compose.ui.unit.sp
import com.sazumi.kittera.R

val sazumi_ink = Color(0xFF0E0E10)
val sazumi_raised = Color(0xFF1C1C1F)
val sazumi_line = Color(0xFF34343A)
val sazumi_text = Color(0xFFF5F1EA)
val sazumi_muted = Color(0xFFAFAAA2)
val sazumi_ginger = Color(0xFFFF9F45)

private fun roboto(sazumi_weight: FontWeight) = Font(
    resId = R.font.roboto,
    weight = sazumi_weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(sazumi_weight.weight))
)

private val sazumi_roboto = FontFamily(
    roboto(FontWeight.Normal),
    roboto(FontWeight.Medium),
    roboto(FontWeight.Bold)
)

private fun style(sazumi_size: Int, sazumi_height: Int, sazumi_weight: FontWeight) = TextStyle(
    fontFamily = sazumi_roboto,
    fontSize = sazumi_size.sp,
    lineHeight = sazumi_height.sp,
    fontWeight = sazumi_weight
)

private val sazumi_typography = Typography(
    displaySmall = style(40, 48, FontWeight.Bold),
    headlineMedium = style(28, 36, FontWeight.Bold),
    titleMedium = style(16, 24, FontWeight.Medium),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    labelLarge = style(16, 24, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium)
)

private val sazumi_colors = darkColorScheme(
    primary = sazumi_ginger,
    onPrimary = sazumi_ink,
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
