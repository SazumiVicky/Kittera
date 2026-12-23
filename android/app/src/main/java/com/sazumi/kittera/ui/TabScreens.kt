package com.sazumi.kittera.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
        sazumi_bottom = barSpace(),
        sazumi_reserve = 524.dp,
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
            .pane()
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
    val sazumi_bar_space = barSpace()
    val sazumi_insets = WindowInsets.safeDrawing.asPaddingValues()
    val sazumi_direction = LocalLayoutDirection.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(148.dp),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(
            start = sazumi_insets.calculateStartPadding(sazumi_direction) + 20.dp,
            top = sazumi_insets.calculateTopPadding() + 24.dp,
            end = sazumi_insets.calculateEndPadding(sazumi_direction) + 20.dp,
            bottom = sazumi_insets.calculateBottomPadding() + 24.dp + sazumi_bar_space
        )
    ) {
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                ScreenTitle("History")
                if (sazumi_items.isNotEmpty()) {
                    Text(
                        text = if (sazumi_items.size == 1) "1 upload" else "${sazumi_items.size} uploads",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sazumi_muted
                    )
                }
            }
        }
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
        CatIcon(
            sazumi_cat = remember { nextCat() },
            sazumi_modifier = Modifier
                .appear(0)
                .size(104.dp)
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
    val sazumi_valid = sazumi_item.sazumi_status == HistoryStatus.Ready &&
        System.currentTimeMillis() < sazumi_item.sazumi_expires_at
    val sazumi_shape = RoundedCornerShape(24.dp)
    Box(
        sazumi_modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(sazumi_shape)
            .background(sazumi_raised)
            .rim(sazumi_shape)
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
                    .background(sazumi_ink.copy(alpha = 0.64f), CircleShape)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "Delete from history",
                    tint = sazumi_text,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(sazumi_shade)
                .padding(start = 14.dp, top = 40.dp, end = 14.dp, bottom = 14.dp)
        ) {
            Text(
                text = when {
                    sazumi_item.sazumi_status == HistoryStatus.Opened -> "Opened in WhatsApp"
                    sazumi_item.sazumi_status == HistoryStatus.Failed -> "Upload failed"
                    sazumi_valid -> "Code ready"
                    else -> "Code expired"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (sazumi_valid) sazumi_ginger else sazumi_text
            )
            Text(sazumi_date, style = MaterialTheme.typography.labelMedium, color = sazumi_text)
        }
    }
}

private val sazumi_shade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.45f to sazumi_ink.copy(alpha = 0.62f),
    1f to sazumi_ink.copy(alpha = 0.88f)
)

private const val sazumi_support = "root@sazu.me"
private const val sazumi_source = "github.com/SazumiVicky/Kittera"

@Composable
fun AboutScreen() {
    val sazumi_context = LocalContext.current
    AdaptivePane(
        sazumi_bottom = barSpace(),
        sazumi_fraction = null,
        sazumi_top = {},
        sazumi_hero = { AboutHeader(it) }
    ) {
        AboutSection("Support", 3) {
            AboutRow(R.drawable.ic_mail, "Email support", sazumi_support) {
                openLink(
                    sazumi_context,
                    Intent(
                        Intent.ACTION_SENDTO,
                        Uri.parse("mailto:$sazumi_support?subject=" + Uri.encode("Kittera ${BuildConfig.VERSION_NAME}"))
                    ),
                    sazumi_support
                )
            }
            AboutRow(R.drawable.ic_code, "Source code", sazumi_source) {
                openLink(
                    sazumi_context,
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://$sazumi_source")),
                    sazumi_source
                )
            }
        }
        AboutSection("Privacy", 5) {
            AboutRow(R.drawable.ic_photo, "Only what you choose", "Kittera reads the photo or video you pick, nothing else.")
            AboutRow(R.drawable.ic_lock, "Encrypted upload", "Your file only goes to the chat that sends the code.")
            AboutRow(R.drawable.ic_delete, "Deleted in minutes", "Right after it is sent, or after 10 minutes.")
            AboutRow(R.drawable.ic_history, "Nothing kept", "We don't keep your number or messages. Your history stays on this phone.")
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .appear(7)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text("Made by Viki", style = MaterialTheme.typography.titleMedium, color = sazumi_text)
            Text("PT Sazumi Cloud Inc.", style = MaterialTheme.typography.bodyMedium, color = sazumi_muted)
            Text(
                text = "Not affiliated with WhatsApp or Meta.",
                style = MaterialTheme.typography.bodyMedium,
                color = sazumi_muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun openLink(sazumi_context: Context, sazumi_intent: Intent, sazumi_label: String) {
    try {
        sazumi_context.startActivity(sazumi_intent)
    } catch (sazumi_error: ActivityNotFoundException) {
        Toast.makeText(sazumi_context, sazumi_label, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun AboutHeader(sazumi_modifier: Modifier) {
    val sazumi_pop = remember { Animatable(0.6f) }
    var sazumi_cat by remember { mutableStateOf(nextCat()) }
    LaunchedEffect(sazumi_cat) {
        sazumi_pop.snapTo(0.6f)
        sazumi_pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 240f))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = sazumi_modifier.padding(vertical = 16.dp)
    ) {
        CatIcon(
            sazumi_cat = sazumi_cat,
            sazumi_modifier = Modifier
                .size(112.dp)
                .graphicsLayer {
                    scaleX = sazumi_pop.value
                    scaleY = sazumi_pop.value
                    rotationZ = (sazumi_pop.value - 1f) * 30f
                }
                .clip(sazumi_icon_shape)
                .clickable(onClickLabel = "Show another cat") { sazumi_cat = nextCat() }
        )
        Text(
            text = "Kittera",
            style = MaterialTheme.typography.displayMedium,
            color = sazumi_text,
            modifier = Modifier
                .appear(1)
                .semantics { heading() }
        )
        Text(
            text = "WhatsApp status in original quality",
            style = MaterialTheme.typography.bodyLarge,
            color = sazumi_muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.appear(2)
        )
        Text(
            text = "Version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = sazumi_text,
            modifier = Modifier
                .appear(3)
                .background(sazumi_line, CircleShape)
                .rim(CircleShape)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun AboutSection(sazumi_title: String, sazumi_order: Int, sazumi_rows: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.appear(sazumi_order)
    ) {
        Text(
            text = sazumi_title,
            style = MaterialTheme.typography.titleLarge,
            color = sazumi_text,
            modifier = Modifier
                .padding(start = 4.dp)
                .semantics { heading() }
        )
        Column(
            Modifier
                .fillMaxWidth()
                .pane()
                .padding(vertical = 8.dp),
            content = sazumi_rows
        )
    }
}

@Composable
private fun AboutRow(
    @DrawableRes sazumi_icon: Int,
    sazumi_title: String,
    sazumi_detail: String,
    sazumi_on_click: (() -> Unit)? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (sazumi_on_click != null) Modifier.clickable(onClick = sazumi_on_click) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(sazumi_line, RoundedCornerShape(14.dp))
        ) {
            Icon(
                painter = painterResource(sazumi_icon),
                contentDescription = null,
                tint = sazumi_text,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(sazumi_title, style = MaterialTheme.typography.titleMedium, color = sazumi_text)
            Text(sazumi_detail, style = MaterialTheme.typography.bodyMedium, color = sazumi_muted)
        }
        if (sazumi_on_click != null) {
            Icon(
                painter = painterResource(R.drawable.ic_next),
                contentDescription = null,
                tint = sazumi_muted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
