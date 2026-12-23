package com.sazumi.kittera.ui

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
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
import com.sazumi.kittera.KitteraState
import com.sazumi.kittera.R
import com.sazumi.kittera.UploadPhase
import com.sazumi.kittera.media.MediaInfo
import com.sazumi.kittera.media.MediaKind
import com.sazumi.kittera.media.sazumi_max_status_seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PreviewScreen(
    sazumi_state: KitteraState,
    sazumi_on_back: () -> Unit,
    sazumi_on_upload: () -> Unit
) {
    val sazumi_media = sazumi_state.sazumi_media ?: return
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (maxWidth > maxHeight && maxWidth >= 560.dp) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                MediaView(
                    sazumi_media,
                    sazumi_state.sazumi_notice,
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    BackRow("Preview", sazumi_on_back)
                    MediaDetails(sazumi_media, sazumi_state.sazumi_limit, sazumi_on_upload)
                }
            }
        } else {
            val sazumi_details_height = maxHeight * 0.5f
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    BackRow("Preview", sazumi_on_back)
                }
                MediaView(
                    sazumi_media,
                    sazumi_state.sazumi_notice,
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .heightIn(max = sazumi_details_height)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    MediaDetails(sazumi_media, sazumi_state.sazumi_limit, sazumi_on_upload)
                }
            }
        }
    }
}

@Composable
private fun MediaView(sazumi_media: MediaInfo, sazumi_paused: Boolean, sazumi_modifier: Modifier) {
    if (sazumi_media.sazumi_kind == MediaKind.Video) {
        VideoPlayer(sazumi_media.sazumi_uri, sazumi_paused, sazumi_modifier)
    } else {
        AsyncImage(
            model = sazumi_media.sazumi_uri,
            contentDescription = "Chosen photo",
            contentScale = ContentScale.Fit,
            modifier = sazumi_modifier
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(sazumi_uri: Uri, sazumi_paused: Boolean, sazumi_modifier: Modifier) {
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
            PlayerView(it).apply {
                setShowNextButton(false)
                setShowPreviousButton(false)
            }
        },
        update = { it.player = sazumi_player },
        onRelease = { it.player = null },
        modifier = sazumi_modifier
    )
}

@Composable
private fun MediaDetails(sazumi_media: MediaInfo, sazumi_limit: Long?, sazumi_on_upload: () -> Unit) {
    val sazumi_video = sazumi_media.sazumi_kind == MediaKind.Video
    val sazumi_too_large = sazumi_limit != null && sazumi_media.isTooLarge(sazumi_limit)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Detail("Size", formatSize(sazumi_media.sazumi_size), Modifier.weight(1f))
        Detail(
            "Resolution",
            "${sazumi_media.sazumi_width} × ${sazumi_media.sazumi_height}",
            Modifier.weight(1f)
        )
        if (sazumi_video) {
            Detail("Length", formatTime(sazumi_media.sazumi_duration_ms / 1000), Modifier.weight(1f))
        }
    }
    Text(
        text = when {
            sazumi_media.sazumi_direct -> "Your file will be sent exactly as it is."
            sazumi_video -> "This video will be converted to MP4 on your phone at its original resolution."
            else -> "This photo will be converted to JPEG on your phone at its original resolution."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = sazumi_muted
    )
    if (sazumi_media.isTooLong()) {
        MessageText("This video is longer than $sazumi_max_status_seconds seconds. WhatsApp may cut it when you post it.")
    }
    if (sazumi_too_large && sazumi_limit != null) {
        MessageText("This file is over the ${sazumi_limit / (1024 * 1024)} MB limit. Trim it or choose another one.")
    }
    PrimaryButton("Upload in HD", sazumi_enabled = !sazumi_too_large, sazumi_on_click = sazumi_on_upload)
}

@Composable
private fun Detail(sazumi_name: String, sazumi_value: String, sazumi_modifier: Modifier) {
    Column(sazumi_modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(sazumi_name, style = MaterialTheme.typography.labelMedium, color = sazumi_muted)
        Text(sazumi_value, style = MaterialTheme.typography.titleMedium, color = sazumi_text)
    }
}

@Composable
fun UploadScreen(
    sazumi_state: KitteraState,
    sazumi_on_cancel: () -> Unit,
    sazumi_on_retry: () -> Unit
) {
    val sazumi_phase = sazumi_state.sazumi_phase
    ScreenColumn(sazumi_centered = true) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 32.dp)
                .fillMaxWidth()
                .height(280.dp)
        ) {
            if (sazumi_phase == UploadPhase.Done) {
                CatArrival()
            } else {
                AsyncImage(
                    model = sazumi_state.sazumi_media?.sazumi_uri,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Text(
            text = when (sazumi_phase) {
                UploadPhase.Checking -> "Checking the bot"
                UploadPhase.Converting -> "Converting on your phone"
                UploadPhase.Uploading ->
                    if (sazumi_state.sazumi_progress >= 1f) "Finishing" else "Uploading"
                UploadPhase.Done -> "Upload complete"
                UploadPhase.Failed -> "Upload stopped"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = sazumi_text,
            textAlign = TextAlign.Center
        )

        when (sazumi_phase) {
            UploadPhase.Done -> Unit

            UploadPhase.Failed -> {
                MessageText(sazumi_state.sazumi_message)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton("Try again", sazumi_on_click = sazumi_on_retry)
                    SecondaryButton("Back to preview", sazumi_on_cancel)
                }
            }

            else -> {
                ProgressLine(sazumi_phase, sazumi_state.sazumi_progress)
                SecondaryButton("Cancel", sazumi_on_cancel)
            }
        }
    }
}

@Composable
private fun ProgressLine(sazumi_phase: UploadPhase, sazumi_progress: Float) {
    val sazumi_known = sazumi_phase != UploadPhase.Checking && sazumi_progress > 0f && sazumi_progress < 1f
    val sazumi_line_modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (sazumi_known) {
            LinearProgressIndicator(
                progress = { sazumi_progress },
                modifier = sazumi_line_modifier,
                color = sazumi_ginger,
                trackColor = sazumi_raised
            )
        } else {
            LinearProgressIndicator(
                modifier = sazumi_line_modifier,
                color = sazumi_ginger,
                trackColor = sazumi_raised
            )
        }
        Text(
            text = if (sazumi_known) "${(sazumi_progress * 100).toInt()}%" else "Please wait",
            style = MaterialTheme.typography.bodyLarge,
            color = sazumi_muted
        )
    }
}

@Composable
private fun CatArrival() {
    val sazumi_scale = remember { Animatable(0.8f) }
    val sazumi_alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { sazumi_alpha.animateTo(1f, tween(150)) }
        sazumi_scale.animateTo(1f, tween(250))
    }
    Icon(
        painter = painterResource(R.drawable.ic_cat),
        contentDescription = null,
        tint = sazumi_ginger,
        modifier = Modifier
            .size(120.dp)
            .graphicsLayer {
                scaleX = sazumi_scale.value
                scaleY = sazumi_scale.value
                alpha = sazumi_alpha.value
            }
    )
}

@Composable
fun ReadyScreen(
    sazumi_state: KitteraState,
    sazumi_on_back: () -> Unit,
    sazumi_on_open: (String) -> Unit,
    sazumi_on_retry: () -> Unit
) {
    val sazumi_ticket = sazumi_state.sazumi_ticket ?: return
    var sazumi_now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sazumi_ticket) {
        while (true) {
            sazumi_now = System.currentTimeMillis()
            delay(500)
        }
    }
    val sazumi_left = (sazumi_ticket.sazumi_expires_at - sazumi_now + 999) / 1000
    val sazumi_expired = sazumi_left <= 0

    ScreenColumn {
        BackRow("Ready", sazumi_on_back)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(sazumi_raised)
                .padding(24.dp)
        ) {
            Text(
                text = sazumi_ticket.sazumi_code,
                style = MaterialTheme.typography.headlineMedium,
                color = if (sazumi_expired) sazumi_muted else sazumi_text,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (sazumi_expired) "This code has expired" else "Expires in ${formatTime(sazumi_left)}",
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = if (sazumi_expired) sazumi_ginger else sazumi_muted
            )
        }

        if (sazumi_expired) {
            PrimaryButton("Upload again", sazumi_on_click = sazumi_on_retry)
        } else {
            PrimaryButton("Get it on WhatsApp") { sazumi_on_open(sazumi_ticket.sazumi_wa_link) }
        }
        MessageText(sazumi_state.sazumi_message)

        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Step(1, "Send the code", "WhatsApp opens with the code already typed.")
            Step(2, "Forward the reply", "Hold the photo or video the bot sends, then tap forward.")
            Step(3, "Choose My status", "Pick My status and send it.")
        }
    }
}

@Composable
private fun Step(sazumi_number: Int, sazumi_title: String, sazumi_detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("$sazumi_number", style = MaterialTheme.typography.titleMedium, color = sazumi_ginger)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(sazumi_title, style = MaterialTheme.typography.titleMedium, color = sazumi_text)
            Text(sazumi_detail, style = MaterialTheme.typography.bodyMedium, color = sazumi_muted)
        }
    }
}
