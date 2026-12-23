package com.sazumi.kittera.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sazumi.kittera.R
import java.util.Locale

val LocalRail = staticCompositionLocalOf { false }

@Composable
fun barSpace(): Dp = if (LocalRail.current) 0.dp else 96.dp

@Composable
fun AdaptivePane(
    sazumi_top: @Composable () -> Unit,
    sazumi_hero: @Composable (Modifier) -> Unit,
    sazumi_fraction: Float? = 0.5f,
    sazumi_reserve: Dp? = null,
    sazumi_bottom: Dp = 0.dp,
    sazumi_body: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight && maxWidth >= 600.dp) {
            val sazumi_space = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                .padding(top = 16.dp, bottom = 16.dp + sazumi_bottom)
            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 1200.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 24.dp)
            ) {
                sazumi_hero(
                    if (sazumi_fraction == null) {
                        Modifier
                            .weight(1f)
                            .then(sazumi_space)
                    } else {
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(sazumi_space)
                    }
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .then(sazumi_space)
                ) {
                    sazumi_top()
                    sazumi_body()
                }
            }
        } else {
            val sazumi_height = if (sazumi_reserve != null) {
                (maxHeight - sazumi_reserve).coerceIn(196.dp, 560.dp)
            } else {
                (maxHeight * (sazumi_fraction ?: 0f)).coerceIn(180.dp, 560.dp)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp + sazumi_bottom)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                ) {
                    sazumi_top()
                    sazumi_hero(
                        if (sazumi_fraction == null) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .height(sazumi_height)
                        }
                    )
                    sazumi_body()
                }
            }
        }
    }
}

@Composable
fun PrimaryButton(
    sazumi_label: String,
    sazumi_enabled: Boolean = true,
    sazumi_modifier: Modifier = Modifier,
    sazumi_on_click: () -> Unit
) {
    FilledButton(sazumi_label, sazumi_enabled, sazumi_text, sazumi_ink, sazumi_modifier, sazumi_on_click)
}

@Composable
fun SecondaryButton(
    sazumi_label: String,
    sazumi_modifier: Modifier = Modifier,
    sazumi_on_click: () -> Unit
) {
    FilledButton(sazumi_label, true, sazumi_line, sazumi_text, sazumi_modifier, sazumi_on_click, sazumi_rimmed = true)
}

@Composable
private fun FilledButton(
    sazumi_label: String,
    sazumi_enabled: Boolean,
    sazumi_container: Color,
    sazumi_content: Color,
    sazumi_modifier: Modifier,
    sazumi_on_click: () -> Unit,
    sazumi_rimmed: Boolean = false
) {
    val sazumi_shape = RoundedCornerShape(30.dp)
    val sazumi_source = remember { MutableInteractionSource() }
    Button(
        onClick = sazumi_on_click,
        enabled = sazumi_enabled,
        shape = sazumi_shape,
        interactionSource = sazumi_source,
        colors = ButtonDefaults.buttonColors(
            containerColor = sazumi_container,
            contentColor = sazumi_content,
            disabledContainerColor = sazumi_raised,
            disabledContentColor = sazumi_muted
        ),
        modifier = sazumi_modifier
            .pressScale(sazumi_source)
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (sazumi_rimmed) Modifier.rim(sazumi_shape) else Modifier)
    ) {
        Text(sazumi_label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun ScreenTitle(sazumi_title: String) {
    Text(
        text = sazumi_title,
        style = MaterialTheme.typography.headlineMedium,
        color = sazumi_text,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
fun BackRow(sazumi_title: String, sazumi_on_back: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(
            onClick = sazumi_on_back,
            modifier = Modifier
                .offset(x = (-12).dp)
                .size(48.dp)
        ) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = sazumi_text)
        }
        Text(
            text = sazumi_title,
            style = MaterialTheme.typography.titleLarge,
            color = sazumi_text,
            modifier = Modifier
                .offset(x = (-12).dp)
                .semantics { heading() }
        )
    }
}

@Composable
fun MessageText(sazumi_message: String?) {
    if (sazumi_message == null) return
    Text(
        text = sazumi_message,
        style = MaterialTheme.typography.bodyLarge,
        color = sazumi_ginger,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

fun formatSize(sazumi_bytes: Long): String {
    val sazumi_kilobytes = sazumi_bytes / 1024.0
    return if (sazumi_kilobytes < 1024) {
        String.format(Locale.US, "%.0f KB", sazumi_kilobytes)
    } else {
        String.format(Locale.US, "%.1f MB", sazumi_kilobytes / 1024)
    }
}

fun formatTime(sazumi_seconds: Long): String =
    String.format(Locale.US, "%d:%02d", sazumi_seconds / 60, sazumi_seconds % 60)
