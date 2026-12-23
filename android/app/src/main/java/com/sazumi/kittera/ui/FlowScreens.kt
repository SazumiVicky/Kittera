package com.sazumi.kittera.ui

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import com.sazumi.kittera.KitteraState
import com.sazumi.kittera.R
import com.sazumi.kittera.UploadPhase
import com.sazumi.kittera.media.MediaInfo
import com.sazumi.kittera.media.MediaKind
import com.sazumi.kittera.media.sazumi_max_status_seconds
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val sazumi_media_shape = RoundedCornerShape(28.dp)

@Composable
private fun rememberTiny(sazumi_uri: Uri, sazumi_pixels: Int): ImageRequest {
    val sazumi_context = LocalContext.current
    return remember(sazumi_uri, sazumi_pixels) {
        ImageRequest.Builder(sazumi_context)
            .data(sazumi_uri)
            .size(sazumi_pixels)
            .memoryCacheKey("$sazumi_uri#$sazumi_pixels")
            .precision(Precision.EXACT)
            .build()
    }
}

@Composable
fun PreviewScreen(
    sazumi_state: KitteraState,
    sazumi_on_back: () -> Unit,
    sazumi_on_upload: () -> Unit
) {
    val sazumi_media = sazumi_state.sazumi_media ?: return
    AdaptivePane(
        sazumi_fraction = 0.54f,
        sazumi_top = { BackRow("Preview", sazumi_on_back) },
        sazumi_hero = { MediaView(sazumi_media, sazumi_state.sazumi_notice, it.appear(0)) }
    ) {
        MediaDetails(sazumi_media, sazumi_state.sazumi_limit, sazumi_on_upload)
    }
}

@Composable
private fun MediaView(sazumi_media: MediaInfo, sazumi_paused: Boolean, sazumi_modifier: Modifier) {
    Box(
        sazumi_modifier
            .clip(sazumi_media_shape)
            .background(sazumi_raised)
            .rim(sazumi_media_shape)
    ) {
        if (sazumi_media.sazumi_kind == MediaKind.Video) {
            VideoPlayer(sazumi_media.sazumi_uri, sazumi_paused)
        } else {
            AsyncImage(
                model = rememberTiny(sazumi_media.sazumi_uri, 10),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.45f,
                modifier = Modifier.fillMaxSize()
            )
            AsyncImage(
                model = sazumi_media.sazumi_uri,
                contentDescription = "Chosen photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(sazumi_uri: Uri, sazumi_paused: Boolean) {
    val sazumi_context = LocalContext.current
    val sazumi_player = remember(sazumi_uri) {
        ExoPlayer.Builder(sazumi_context).build().apply {
            setMediaItem(MediaItem.fromUri(sazumi_uri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }
    DisposableEffect(sazumi_player) {
        onDispose { sazumi_player.release() }
    }
    LaunchedEffect(sazumi_paused, sazumi_player) {
        if (sazumi_paused) sazumi_player.pause()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { sazumi_player.pause() }
    AndroidView(
        factory = {
            (LayoutInflater.from(it).inflate(R.layout.player_view, null) as PlayerView).apply {
                setShowNextButton(false)
                setShowPreviousButton(false)
            }
        },
        update = { it.player = sazumi_player },
        onRelease = { it.player = null },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun MediaDetails(sazumi_media: MediaInfo, sazumi_limit: Long?, sazumi_on_upload: () -> Unit) {
    val sazumi_video = sazumi_media.sazumi_kind == MediaKind.Video
    val sazumi_too_large = sazumi_limit != null && sazumi_media.isTooLarge(sazumi_limit)

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .appear(1)
            .fillMaxWidth()
            .pane()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Detail("Size", formatSize(sazumi_media.sazumi_size), Modifier.weight(1f))
        Detail(
            "Resolution",
            "${sazumi_media.sazumi_width} × ${sazumi_media.sazumi_height}",
            Modifier.weight(1.5f)
        )
        if (sazumi_video) {
            Detail("Length", formatTime(sazumi_media.sazumi_duration_ms / 1000), Modifier.weight(0.7f))
        }
    }
    Text(
        text = when {
            sazumi_media.sazumi_direct -> "Your file will be sent exactly as it is."
            sazumi_video -> "This video will be converted to MP4 on your phone at its original resolution."
            else -> "This photo will be converted to JPEG on your phone at its original resolution."
        },
        style = MaterialTheme.typography.bodyLarge,
        color = sazumi_muted,
        modifier = Modifier.appear(2)
    )
    if (sazumi_media.isTooLong()) {
        MessageText("This video is longer than $sazumi_max_status_seconds seconds. WhatsApp may cut it when you post it.")
    }
    if (sazumi_too_large && sazumi_limit != null) {
        MessageText("This file is over the ${sazumi_limit / (1024 * 1024)} MB limit. Trim it or choose another one.")
    }
    PrimaryButton(
        sazumi_label = "Upload in HD",
        sazumi_enabled = !sazumi_too_large,
        sazumi_modifier = Modifier.appear(3),
        sazumi_on_click = sazumi_on_upload
    )
}

@Composable
private fun Detail(sazumi_name: String, sazumi_value: String, sazumi_modifier: Modifier) {
    Column(sazumi_modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(sazumi_name, style = MaterialTheme.typography.bodyMedium, color = sazumi_muted)
        Text(sazumi_value, style = MaterialTheme.typography.titleMedium, color = sazumi_text)
    }
}

@Composable
fun UploadScreen(
    sazumi_state: KitteraState,
    sazumi_on_cancel: () -> Unit,
    sazumi_on_retry: () -> Unit
) {
    val sazumi_media = sazumi_state.sazumi_media ?: return
    val sazumi_phase = sazumi_state.sazumi_phase
    var sazumi_held by remember { mutableFloatStateOf(0f) }
    val sazumi_target = when (sazumi_phase) {
        UploadPhase.Checking -> 0f
        UploadPhase.Converting -> sazumi_state.sazumi_progress * 0.5f
        UploadPhase.Uploading ->
            if (sazumi_media.sazumi_direct) sazumi_state.sazumi_progress else 0.5f + sazumi_state.sazumi_progress * 0.5f
        UploadPhase.Done -> 1f
        UploadPhase.Failed -> sazumi_held
    }
    SideEffect { sazumi_held = sazumi_target }
    val sazumi_progress = animateFloatAsState(sazumi_target, tween(500, easing = sazumi_ease), label = "progress")

    AdaptivePane(
        sazumi_fraction = 0.5f,
        sazumi_top = {},
        sazumi_hero = { sazumi_modifier ->
            Box(sazumi_modifier.appear(0), contentAlignment = Alignment.Center) {
                RevealMedia(sazumi_media) { sazumi_progress.value }
                if (sazumi_phase == UploadPhase.Done) LogoArrival()
            }
        }
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .appear(1)
                .clearAndSetSemantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(sazumi_target, 0f..1f)
                }
        ) {
            ProgressNumber(Modifier.alignByBaseline()) { sazumi_progress.value }
            Text(
                "%",
                style = MaterialTheme.typography.displaySmall,
                color = sazumi_muted,
                modifier = Modifier.alignByBaseline()
            )
        }
        AnimatedContent(
            targetState = when (sazumi_phase) {
                UploadPhase.Checking -> "Checking the bot"
                UploadPhase.Converting -> "Converting on your phone"
                UploadPhase.Uploading -> if (sazumi_state.sazumi_progress >= 1f) "Finishing" else "Uploading"
                UploadPhase.Done -> "Upload complete"
                UploadPhase.Failed -> "Upload stopped"
            },
            transitionSpec = {
                (slideInVertically(tween(350, easing = sazumi_ease)) { it / 2 } + fadeIn(tween(250))) togetherWith
                    (slideOutVertically(tween(250)) { -it / 2 } + fadeOut(tween(150)))
            },
            label = "phase"
        ) { sazumi_title ->
            Text(sazumi_title, style = MaterialTheme.typography.titleLarge, color = sazumi_text)
        }
        when (sazumi_phase) {
            UploadPhase.Done -> Unit

            UploadPhase.Failed -> {
                MessageText(sazumi_state.sazumi_message)
                PrimaryButton("Try again", sazumi_modifier = Modifier.appear(0), sazumi_on_click = sazumi_on_retry)
                SecondaryButton("Back to preview", Modifier.appear(1), sazumi_on_cancel)
            }

            else -> SecondaryButton("Cancel", Modifier.appear(2), sazumi_on_cancel)
        }
    }
}

@Composable
private fun ProgressNumber(sazumi_modifier: Modifier, sazumi_progress: () -> Float) {
    val sazumi_percent by remember { derivedStateOf { (sazumi_progress() * 100).roundToInt() } }
    Text(
        "$sazumi_percent",
        style = MaterialTheme.typography.displayLarge,
        color = sazumi_text,
        modifier = sazumi_modifier
    )
}

@Composable
private fun RevealMedia(sazumi_media: MediaInfo, sazumi_progress: () -> Float) {
    val sazumi_pulse = rememberInfiniteTransition(label = "edge").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "edge"
    )
    val sazumi_ratio = (sazumi_media.sazumi_width.coerceAtLeast(1).toFloat() /
        sazumi_media.sazumi_height.coerceAtLeast(1)).coerceIn(0.4f, 2.5f)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .aspectRatio(sazumi_ratio, matchHeightConstraintsFirst = sazumi_ratio < maxWidth / maxHeight)
                .clip(sazumi_media_shape)
                .background(sazumi_raised)
                .rim(sazumi_media_shape)
        ) {
            AsyncImage(
                model = rememberTiny(sazumi_media.sazumi_uri, 20),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.6f,
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxSize()
            )
            AsyncImage(
                model = sazumi_media.sazumi_uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val sazumi_shown = sazumi_progress()
                        val sazumi_edge = size.height * (1f - sazumi_shown)
                        clipRect(top = sazumi_edge) { this@drawWithContent.drawContent() }
                        if (sazumi_shown < 0.995f) {
                            val sazumi_thickness = 2.dp.toPx()
                            drawRect(
                                color = sazumi_ginger,
                                topLeft = Offset(0f, sazumi_edge - sazumi_thickness),
                                size = Size(size.width, sazumi_thickness),
                                alpha = sazumi_pulse.value
                            )
                        }
                    }
            )
        }
    }
}

@Composable
private fun LogoArrival() {
    val sazumi_pop = remember { Animatable(0f) }
    val sazumi_burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { sazumi_burst.animateTo(1f, tween(1100, easing = sazumi_ease)) }
        sazumi_pop.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 260f))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(120.dp)
            .drawBehind {
                val sazumi_spread = sazumi_burst.value
                val sazumi_fade = 1f - sazumi_spread
                for (sazumi_ring in 1..2) {
                    val sazumi_grow = size.width * 0.32f * sazumi_ring * sazumi_spread
                    drawRoundRect(
                        color = sazumi_text,
                        topLeft = Offset(-sazumi_grow / 2, -sazumi_grow / 2),
                        size = Size(size.width + sazumi_grow, size.height + sazumi_grow),
                        cornerRadius = CornerRadius(28.dp.toPx() + sazumi_grow / 3),
                        alpha = sazumi_fade / sazumi_ring,
                        style = Stroke(2.dp.toPx())
                    )
                }
                repeat(12) { sazumi_dot ->
                    val sazumi_angle = sazumi_dot * PI.toFloat() / 6f
                    val sazumi_reach = size.width * (0.5f + sazumi_spread * if (sazumi_dot % 2 == 0) 0.62f else 0.44f)
                    drawCircle(
                        color = if (sazumi_dot % 2 == 0) sazumi_ginger else sazumi_text,
                        radius = 4.dp.toPx() * sazumi_fade,
                        center = center + Offset(cos(sazumi_angle), sin(sazumi_angle)) * sazumi_reach
                    )
                }
            }
    ) {
        CatIcon(
            sazumi_cat = remember { nextCat() },
            sazumi_modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = sazumi_pop.value
                    scaleY = sazumi_pop.value
                    rotationZ = (1f - sazumi_pop.value) * -24f
                }
        )
    }
}

private fun secondsLeft(sazumi_expires_at: Long) =
    (sazumi_expires_at - System.currentTimeMillis() + 999) / 1000

@Composable
fun ReadyScreen(
    sazumi_state: KitteraState,
    sazumi_on_back: () -> Unit,
    sazumi_on_open: (String) -> Unit,
    sazumi_on_retry: () -> Unit
) {
    val sazumi_ticket = sazumi_state.sazumi_ticket ?: return
    var sazumi_left by remember(sazumi_ticket) {
        mutableLongStateOf(secondsLeft(sazumi_ticket.sazumi_expires_at))
    }
    val sazumi_total = remember(sazumi_ticket) { sazumi_left.coerceAtLeast(1L) }
    LaunchedEffect(sazumi_ticket) {
        while (true) {
            sazumi_left = secondsLeft(sazumi_ticket.sazumi_expires_at)
            delay(500)
        }
    }
    val sazumi_expired = sazumi_left <= 0
    val sazumi_share = (sazumi_left.toFloat() / sazumi_total).coerceIn(0f, 1f)

    AdaptivePane(
        sazumi_fraction = null,
        sazumi_top = { BackRow("Ready", sazumi_on_back) },
        sazumi_hero = { sazumi_modifier ->
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = sazumi_modifier
                    .appear(0)
                    .pane()
                    .padding(20.dp)
            ) {
                Box(Modifier.fillMaxWidth()) {
                    CodeView(sazumi_ticket.sazumi_code, sazumi_expired)
                    CatIcon(
                        sazumi_cat = remember { nextCat() },
                        sazumi_modifier = Modifier
                            .align(Alignment.TopEnd)
                            .appear(4)
                            .size(72.dp)
                    )
                }
                TimeLine(sazumi_share)
                Text(
                    text = if (sazumi_expired) "This code has expired" else "Expires in ${formatTime(sazumi_left)}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    color = if (sazumi_expired) sazumi_ginger else sazumi_muted
                )
            }
        }
    ) {
        if (sazumi_expired) {
            PrimaryButton("Upload again", sazumi_on_click = sazumi_on_retry)
        } else {
            PrimaryButton("Get it on WhatsApp", sazumi_modifier = Modifier.appear(8)) {
                sazumi_on_open(sazumi_ticket.sazumi_wa_link)
            }
        }
        MessageText(sazumi_state.sazumi_message)
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .appear(9)
                .fillMaxWidth()
                .pane()
                .padding(20.dp)
        ) {
            Step(1, "Send the code", "WhatsApp opens with the message already typed.")
            Step(2, "Forward the reply", "Hold the photo or video the bot sends, then tap Forward.")
            Step(3, "Choose My status", "Pick My status and send it.")
        }
    }
}

@Composable
private fun CodeView(sazumi_code: String, sazumi_expired: Boolean) {
    Column(Modifier.clearAndSetSemantics { contentDescription = "Code $sazumi_code" }) {
        val sazumi_prefix = sazumi_code.substringBeforeLast('-', "")
        if (sazumi_prefix.isNotEmpty()) {
            Text(
                sazumi_prefix,
                style = MaterialTheme.typography.titleMedium,
                color = sazumi_muted,
                modifier = Modifier.appear(0)
            )
        }
        sazumi_code.substringAfterLast('-').chunked(4).forEachIndexed { sazumi_row, sazumi_group ->
            Row {
                sazumi_group.forEachIndexed { sazumi_column, sazumi_letter ->
                    Text(
                        "$sazumi_letter",
                        style = MaterialTheme.typography.displayMedium,
                        color = if (sazumi_expired) sazumi_line else sazumi_text,
                        modifier = Modifier.appear(1 + sazumi_row * 2 + sazumi_column)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeLine(sazumi_share: Float) {
    val sazumi_shown = animateFloatAsState(sazumi_share, tween(500), label = "time")
    Box(
        Modifier
            .fillMaxWidth()
            .height(4.dp)
            .drawBehind {
                val sazumi_corner = CornerRadius(size.height / 2)
                drawRoundRect(sazumi_line, cornerRadius = sazumi_corner)
                drawRoundRect(
                    sazumi_ginger,
                    size = Size(size.width * sazumi_shown.value, size.height),
                    cornerRadius = sazumi_corner
                )
            }
    )
}

@Composable
private fun Step(sazumi_number: Int, sazumi_title: String, sazumi_detail: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .appear(9 + sazumi_number * 2)
            .drawBehind {
                if (sazumi_number == 3) return@drawBehind
                val sazumi_x = if (layoutDirection == LayoutDirection.Rtl) size.width - 16.dp.toPx() else 16.dp.toPx()
                drawLine(
                    color = sazumi_line,
                    start = Offset(sazumi_x, 38.dp.toPx()),
                    end = Offset(sazumi_x, size.height + 14.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .background(sazumi_line, CircleShape)
                .rim(CircleShape)
        ) {
            Text("$sazumi_number", style = MaterialTheme.typography.titleMedium, color = sazumi_text)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
            Text(sazumi_title, style = MaterialTheme.typography.titleMedium, color = sazumi_text)
            Text(sazumi_detail, style = MaterialTheme.typography.bodyLarge, color = sazumi_muted)
        }
    }
}
