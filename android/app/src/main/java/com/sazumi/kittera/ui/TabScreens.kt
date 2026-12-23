package com.sazumi.kittera.ui

import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    AdaptivePane(
        sazumi_bottom = sazumi_bar_space,
        sazumi_top = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .appear(0)
            ) {
                Text(
                    text = "Kittera",
                    style = MaterialTheme.typography.titleLarge,
                    color = sazumi_text,
                    modifier = Modifier.semantics { heading() }
                )
                BotStatusRow(sazumi_state.sazumi_bot)
            }
        },
        sazumi_hero = { HeroScene(it.appear(1)) }
    ) {
        Text(
            text = "Post it the way you shot it",
            style = MaterialTheme.typography.displaySmall,
            color = sazumi_text,
            modifier = Modifier.appear(2)
        )
        PrimaryButton(
            sazumi_label = if (sazumi_state.sazumi_opening) "Opening file" else "Choose photo or video",
            sazumi_enabled = !sazumi_state.sazumi_opening,
            sazumi_modifier = Modifier.appear(3),
            sazumi_on_click = sazumi_on_choose
        )
        MessageText(sazumi_state.sazumi_message)
        WhatsAppSwitch(sazumi_state.sazumi_whatsapp, Modifier.appear(4), sazumi_on_whatsapp)
    }
}

@Composable
private fun WhatsAppSwitch(
    sazumi_current: WhatsAppChoice,
    sazumi_modifier: Modifier,
    sazumi_on_select: (WhatsAppChoice) -> Unit
) {
    Row(
        modifier = sazumi_modifier
            .fillMaxWidth()
            .background(sazumi_raised, RoundedCornerShape(28.dp))
            .rim(RoundedCornerShape(28.dp))
            .padding(4.dp)
            .slidingThumb(sazumi_current.ordinal, WhatsAppChoice.entries.size, sazumi_line, 24.dp)
            .selectableGroup()
    ) {
        WhatsAppChoice.entries.forEach { sazumi_choice ->
            val sazumi_selected = sazumi_choice == sazumi_current
            val sazumi_color by animateColorAsState(
                targetValue = if (sazumi_selected) sazumi_text else sazumi_muted,
                animationSpec = tween(200),
                label = "choice"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .selectable(
                        selected = sazumi_selected,
                        role = Role.RadioButton,
                        onClick = { sazumi_on_select(sazumi_choice) }
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = sazumi_choice.sazumi_label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = sazumi_color,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BotStatusRow(sazumi_status: BotStatus) {
    val sazumi_dot by animateColorAsState(
        targetValue = if (sazumi_status == BotStatus.Online) sazumi_ginger else sazumi_muted,
        animationSpec = tween(400),
        label = "status"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(sazumi_dot, CircleShape)
        )
        Text(
            text = when (sazumi_status) {
                BotStatus.Checking -> "Checking the bot"
                BotStatus.Online -> "Bot online"
                BotStatus.Offline -> "Bot offline"
                BotStatus.NoInternet -> "No internet"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = sazumi_muted
        )
    }
}

@Composable
fun HistoryScreen(sazumi_items: List<HistoryItem>, sazumi_on_delete: (HistoryItem) -> Unit) {
    val sazumi_insets = WindowInsets.safeDrawing.asPaddingValues()
    val sazumi_direction = LocalLayoutDirection.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(148.dp),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        contentPadding = PaddingValues(
            start = sazumi_insets.calculateStartPadding(sazumi_direction) + 20.dp,
            top = sazumi_insets.calculateTopPadding() + 24.dp,
            end = sazumi_insets.calculateEndPadding(sazumi_direction) + 20.dp,
            bottom = sazumi_insets.calculateBottomPadding() + sazumi_bar_space
        )
    ) {
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) { ScreenTitle("History") }
        if (sazumi_items.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { EmptyHistory() }
        }
        items(sazumi_items, key = { it.sazumi_id }) { sazumi_item ->
            HistoryTile(sazumi_item, Modifier.animateItem(), sazumi_on_delete)
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 96.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cat),
            contentDescription = null,
            tint = sazumi_line,
            modifier = Modifier
                .appear(0)
                .size(88.dp)
        )
        Text(
            text = "Photos and videos you upload will show up here.",
            style = MaterialTheme.typography.bodyLarge,
            color = sazumi_muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.appear(2)
        )
    }
}

@Composable
private fun HistoryTile(
    sazumi_item: HistoryItem,
    sazumi_modifier: Modifier,
    sazumi_on_delete: (HistoryItem) -> Unit
) {
    val sazumi_date = DateUtils.formatDateTime(
        LocalContext.current,
        sazumi_item.sazumi_date,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
    )
    Column(sazumi_modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(24.dp))
                .background(sazumi_raised)
                .rim(RoundedCornerShape(24.dp))
        ) {
            AsyncImage(
                model = File(sazumi_item.sazumi_thumbnail),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { sazumi_on_delete(sazumi_item) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(sazumi_ink.copy(alpha = 0.72f), CircleShape)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = "Delete from history",
                        tint = sazumi_text,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Text(
            text = when (sazumi_item.sazumi_status) {
                HistoryStatus.Opened -> "Opened in WhatsApp"
                HistoryStatus.Failed -> "Upload failed"
                HistoryStatus.Ready ->
                    if (System.currentTimeMillis() < sazumi_item.sazumi_expires_at) "Code ready" else "Code expired"
            },
            style = MaterialTheme.typography.titleMedium,
            color = sazumi_text,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(sazumi_date, style = MaterialTheme.typography.bodyMedium, color = sazumi_muted)
    }
}

@Composable
fun AboutScreen() {
    AdaptivePane(
        sazumi_bottom = sazumi_bar_space,
        sazumi_fraction = null,
        sazumi_top = {},
        sazumi_hero = { sazumi_modifier ->
            Column(sazumi_modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Image(
                    painter = painterResource(R.drawable.ic_logo),
                    contentDescription = null,
                    modifier = Modifier
                        .appear(0)
                        .padding(top = 12.dp)
                        .size(72.dp)
                )
                Text(
                    text = "Kittera",
                    style = MaterialTheme.typography.displayMedium,
                    color = sazumi_text,
                    modifier = Modifier
                        .appear(1)
                        .semantics { heading() }
                )
                Column(Modifier.appear(2), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Made by Viki", style = MaterialTheme.typography.titleMedium, color = sazumi_text)
                    Text("PT Sazumi Cloud Inc.", style = MaterialTheme.typography.bodyLarge, color = sazumi_muted)
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = sazumi_muted
                    )
                }
            }
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .appear(3)
                .fillMaxWidth()
                .background(sazumi_raised, RoundedCornerShape(28.dp))
                .rim(RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Text("Privacy", style = MaterialTheme.typography.titleLarge, color = sazumi_text)
            Text(
                text = "Kittera only reads the photo or video you choose. The file is uploaded to our server over " +
                    "an encrypted connection and sent to the WhatsApp chat that sends the code. It is deleted " +
                    "after it is sent, or after 10 minutes. We don't keep your number or your messages. " +
                    "Your history stays on this phone.",
                style = MaterialTheme.typography.bodyLarge,
                color = sazumi_muted
            )
        }
        Text(
            text = "Not affiliated with WhatsApp or Meta.",
            style = MaterialTheme.typography.bodyMedium,
            color = sazumi_muted,
            modifier = Modifier.appear(4)
        )
    }
}
