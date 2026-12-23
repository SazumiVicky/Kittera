package com.sazumi.kittera.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sazumi.kittera.BotStatus
import com.sazumi.kittera.BuildConfig
import com.sazumi.kittera.KitteraState
import com.sazumi.kittera.R
import com.sazumi.kittera.data.HistoryItem
import com.sazumi.kittera.data.HistoryStatus
import com.sazumi.kittera.data.WhatsAppChoice
import java.io.File

@Composable
fun HomeScreen(
    sazumi_state: KitteraState,
    sazumi_on_choose: () -> Unit,
    sazumi_on_whatsapp: (WhatsAppChoice) -> Unit
) {
    ScreenColumn(sazumi_bottom = sazumi_bar_space) {
        Column(
            modifier = Modifier.padding(top = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Kittera",
                style = MaterialTheme.typography.displaySmall,
                color = sazumi_text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Put photos and videos on your WhatsApp status in their original quality.",
                style = MaterialTheme.typography.bodyLarge,
                color = sazumi_muted
            )
        }

        BotStatusRow(sazumi_state.sazumi_bot)

        PrimaryButton(
            sazumi_label = if (sazumi_state.sazumi_opening) "Opening file" else "Choose photo or video",
            sazumi_enabled = !sazumi_state.sazumi_opening,
            sazumi_on_click = sazumi_on_choose
        )
        MessageText(sazumi_state.sazumi_message)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Open codes with", style = MaterialTheme.typography.titleMedium, color = sazumi_text)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                WhatsAppChoice.entries.forEach { sazumi_choice ->
                    val sazumi_selected = sazumi_choice == sazumi_state.sazumi_whatsapp
                    val sazumi_shape = RoundedCornerShape(16.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(sazumi_shape)
                            .border(1.dp, if (sazumi_selected) sazumi_ginger else sazumi_line, sazumi_shape)
                            .selectable(
                                selected = sazumi_selected,
                                role = Role.RadioButton,
                                onClick = { sazumi_on_whatsapp(sazumi_choice) }
                            )
                            .padding(8.dp)
                    ) {
                        Text(
                            text = sazumi_choice.sazumi_label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (sazumi_selected) sazumi_ginger else sazumi_text,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BotStatusRow(sazumi_status: BotStatus) {
    val sazumi_online = sazumi_status == BotStatus.Online
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(if (sazumi_online) sazumi_ginger else sazumi_muted, CircleShape)
        )
        Text(
            text = when (sazumi_status) {
                BotStatus.Checking -> "Checking the bot"
                BotStatus.Online -> "Bot online"
                BotStatus.Offline -> "Bot offline. Try again in a few minutes."
                BotStatus.NoInternet -> "No internet connection"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (sazumi_online) sazumi_text else sazumi_muted
        )
    }
}

@Composable
fun HistoryScreen(sazumi_items: List<HistoryItem>, sazumi_on_delete: (HistoryItem) -> Unit) {
    if (sazumi_items.isEmpty()) {
        ScreenColumn(sazumi_bottom = sazumi_bar_space, sazumi_centered = true) {
            Box(Modifier.fillMaxWidth()) { ScreenTitle("History") }
            Icon(
                painter = painterResource(R.drawable.ic_cat),
                contentDescription = null,
                tint = sazumi_line,
                modifier = Modifier
                    .padding(top = 64.dp)
                    .size(72.dp)
            )
            Text(
                text = "Photos and videos you upload will show up here.",
                style = MaterialTheme.typography.bodyLarge,
                color = sazumi_muted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val sazumi_insets = WindowInsets.safeDrawing.asPaddingValues()
    val sazumi_direction = LocalLayoutDirection.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(
            start = sazumi_insets.calculateStartPadding(sazumi_direction) + 24.dp,
            top = sazumi_insets.calculateTopPadding() + 24.dp,
            end = sazumi_insets.calculateEndPadding(sazumi_direction) + 24.dp,
            bottom = sazumi_insets.calculateBottomPadding() + sazumi_bar_space
        )
    ) {
        item {
            Box(
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) { ScreenTitle("History") }
        }
        items(sazumi_items, key = { it.sazumi_id }) { sazumi_item ->
            HistoryRow(sazumi_item, sazumi_on_delete)
        }
    }
}

@Composable
private fun HistoryRow(sazumi_item: HistoryItem, sazumi_on_delete: (HistoryItem) -> Unit) {
    val sazumi_date = DateUtils.formatDateTime(
        LocalContext.current,
        sazumi_item.sazumi_date,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
    ) {
        AsyncImage(
            model = File(sazumi_item.sazumi_thumbnail),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(sazumi_raised)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = when (sazumi_item.sazumi_status) {
                    HistoryStatus.Opened -> "Opened in WhatsApp"
                    HistoryStatus.Failed -> "Upload failed"
                    HistoryStatus.Ready ->
                        if (System.currentTimeMillis() < sazumi_item.sazumi_expires_at) "Code ready" else "Code expired"
                },
                style = MaterialTheme.typography.titleMedium,
                color = sazumi_text
            )
            Text(sazumi_date, style = MaterialTheme.typography.bodyMedium, color = sazumi_muted)
        }
        IconButton(onClick = { sazumi_on_delete(sazumi_item) }, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = "Delete from history",
                tint = sazumi_muted
            )
        }
    }
}

@Composable
fun AboutScreen() {
    ScreenColumn(sazumi_bottom = sazumi_bar_space) {
        Icon(
            painter = painterResource(R.drawable.ic_cat),
            contentDescription = null,
            tint = sazumi_ginger,
            modifier = Modifier
                .padding(top = 32.dp)
                .size(56.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ScreenTitle("Kittera")
            Text("Made by Viki", style = MaterialTheme.typography.bodyLarge, color = sazumi_text)
            Text("PT Sazumi Cloud Inc.", style = MaterialTheme.typography.bodyLarge, color = sazumi_text)
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = sazumi_muted
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Privacy", style = MaterialTheme.typography.titleMedium, color = sazumi_text)
            Text(
                text = "Kittera only reads the photo or video you choose. The file is uploaded to our server over " +
                    "an encrypted connection and sent to the WhatsApp chat that sends the code. It is deleted " +
                    "after it is sent, or after 10 minutes. We don't keep your number or your messages. " +
                    "Your history stays on this phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = sazumi_muted
            )
        }
        Text(
            text = "Not affiliated with WhatsApp or Meta.",
            style = MaterialTheme.typography.bodyMedium,
            color = sazumi_muted
        )
    }
}
