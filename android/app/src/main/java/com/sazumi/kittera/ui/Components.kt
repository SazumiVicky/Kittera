package com.sazumi.kittera.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

val sazumi_bar_space = 96.dp

@Composable
fun ScreenColumn(
    sazumi_bottom: Dp = 0.dp,
    sazumi_centered: Boolean = false,
    sazumi_content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = sazumi_bottom),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = if (sazumi_centered) Alignment.CenterHorizontally else Alignment.Start,
            content = sazumi_content
        )
    }
}

@Composable
fun PrimaryButton(
    sazumi_label: String,
    sazumi_enabled: Boolean = true,
    sazumi_on_click: () -> Unit
) {
    Button(
        onClick = sazumi_on_click,
        enabled = sazumi_enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = sazumi_ginger,
            contentColor = sazumi_ink,
            disabledContainerColor = sazumi_raised,
            disabledContentColor = sazumi_muted
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Text(sazumi_label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun SecondaryButton(sazumi_label: String, sazumi_on_click: () -> Unit) {
    OutlinedButton(
        onClick = sazumi_on_click,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, sazumi_line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = sazumi_text),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(onClick = sazumi_on_back, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = sazumi_text)
        }
        Text(
            text = sazumi_title,
            style = MaterialTheme.typography.titleMedium,
            color = sazumi_text,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
fun MessageText(sazumi_message: String?) {
    if (sazumi_message == null) return
    Text(
        text = sazumi_message,
        style = MaterialTheme.typography.bodyMedium,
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
