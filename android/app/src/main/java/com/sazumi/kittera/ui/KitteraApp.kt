package com.sazumi.kittera.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.sazumi.kittera.KitteraViewModel
import com.sazumi.kittera.R
import com.sazumi.kittera.Screen
import com.sazumi.kittera.media.MediaKind
import kotlinx.coroutines.delay

private enum class Tab(val sazumi_screen: Screen, val sazumi_label: String, @param:DrawableRes val sazumi_icon: Int) {
    Home(Screen.Home, "Home", R.drawable.ic_home),
    History(Screen.History, "History", R.drawable.ic_history),
    About(Screen.About, "About", R.drawable.ic_info)
}

@Composable
fun KitteraApp(sazumi_model: KitteraViewModel) {
    val sazumi_state by sazumi_model.sazumi_state.collectAsStateWithLifecycle()
    val sazumi_context = LocalContext.current
    val sazumi_owner = LocalLifecycleOwner.current
    val sazumi_backdrop = rememberGlassBackdrop()
    val sazumi_picker = rememberLauncherForActivityResult(PickVisualMedia()) { sazumi_uri ->
        if (sazumi_uri != null) sazumi_model.openMedia(sazumi_uri)
    }
    val sazumi_screen = sazumi_state.sazumi_screen
    val sazumi_video_open = sazumi_screen == Screen.Preview &&
        sazumi_state.sazumi_media?.sazumi_kind == MediaKind.Video

    LaunchedEffect(sazumi_screen, sazumi_owner) {
        if (sazumi_screen != Screen.Home) return@LaunchedEffect
        sazumi_owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                sazumi_model.refreshBot()
                delay(30_000)
            }
        }
    }

    BackHandler(enabled = sazumi_screen != Screen.Home) { sazumi_model.goBack() }

    Box(
        Modifier
            .fillMaxSize()
            .background(sazumi_ink)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (sazumi_video_open) Modifier else Modifier.glassSource(sazumi_backdrop))
                .background(sazumi_ink)
        ) {
            AnimatedContent(
                targetState = sazumi_screen,
                transitionSpec = {
                    val sazumi_side = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(450, easing = sazumi_ease)) { sazumi_side * it / 8 } +
                        fadeIn(tween(280))) togetherWith
                        (slideOutHorizontally(tween(300)) { -sazumi_side * it / 12 } + fadeOut(tween(160)))
                },
                label = "screen"
            ) { sazumi_target ->
                when (sazumi_target) {
                    Screen.Home -> HomeScreen(
                        sazumi_state = sazumi_state,
                        sazumi_on_choose = {
                            sazumi_picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo))
                        },
                        sazumi_on_whatsapp = sazumi_model::chooseWhatsApp
                    )

                    Screen.History -> HistoryScreen(
                        sazumi_items = sazumi_state.sazumi_history,
                        sazumi_on_delete = sazumi_model::deleteHistory
                    )

                    Screen.About -> AboutScreen()

                    Screen.Preview -> PreviewScreen(
                        sazumi_state = sazumi_state,
                        sazumi_on_back = sazumi_model::goBack,
                        sazumi_on_upload = sazumi_model::requestUpload
                    )

                    Screen.Upload -> UploadScreen(
                        sazumi_state = sazumi_state,
                        sazumi_on_cancel = sazumi_model::cancelUpload,
                        sazumi_on_retry = sazumi_model::startUpload
                    )

                    Screen.Ready -> ReadyScreen(
                        sazumi_state = sazumi_state,
                        sazumi_on_back = sazumi_model::goBack,
                        sazumi_on_open = { sazumi_link ->
                            val sazumi_intent = Intent(Intent.ACTION_VIEW, Uri.parse(sazumi_link))
                                .setPackage(sazumi_state.sazumi_whatsapp.sazumi_package)
                            try {
                                sazumi_context.startActivity(sazumi_intent)
                                sazumi_model.markOpened()
                            } catch (sazumi_error: ActivityNotFoundException) {
                                sazumi_model.showMissingWhatsApp()
                            }
                        },
                        sazumi_on_retry = sazumi_model::startUpload
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = Tab.entries.any { it.sazumi_screen == sazumi_screen },
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(450, easing = sazumi_ease)) { it },
            exit = slideOutVertically(tween(280)) { it }
        ) {
            GlassBar(sazumi_screen, sazumi_backdrop, sazumi_model::show)
        }

        GlassSheet(
            sazumi_visible = sazumi_state.sazumi_notice,
            sazumi_backdrop = sazumi_backdrop,
            sazumi_blurred = !sazumi_video_open,
            sazumi_on_close = sazumi_model::closeNotice
        ) {
            ScreenTitle("Before you upload")
            Text(
                "Your file goes through the Kittera server so the WhatsApp bot can send it back to you. " +
                    "It is deleted right after it is sent, or after 10 minutes if the code isn't used.",
                style = MaterialTheme.typography.bodyLarge,
                color = sazumi_text
            )
            PrimaryButton("Continue", sazumi_on_click = sazumi_model::acceptNotice)
            SecondaryButton("Not now", sazumi_on_click = sazumi_model::closeNotice)
        }
    }
}

@Composable
private fun GlassBar(
    sazumi_current: Screen,
    sazumi_backdrop: GlassBackdrop,
    sazumi_on_select: (Screen) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glass(sazumi_backdrop, sazumi_blurred = true)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .slidingThumb(
                    sazumi_index = Tab.entries.indexOfFirst { it.sazumi_screen == sazumi_current }.coerceAtLeast(0),
                    sazumi_count = Tab.entries.size,
                    sazumi_color = Color.White.copy(alpha = 0.08f),
                    sazumi_radius = 28.dp
                )
                .selectableGroup()
        ) {
            Tab.entries.forEach { sazumi_tab ->
                val sazumi_selected = sazumi_tab.sazumi_screen == sazumi_current
                val sazumi_color by animateColorAsState(
                    targetValue = if (sazumi_selected) sazumi_ginger else sazumi_text,
                    animationSpec = tween(250),
                    label = "tab"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .selectable(
                            selected = sazumi_selected,
                            role = Role.Tab,
                            onClick = { sazumi_on_select(sazumi_tab.sazumi_screen) }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        painter = painterResource(sazumi_tab.sazumi_icon),
                        contentDescription = null,
                        tint = sazumi_color,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = sazumi_tab.sazumi_label,
                        style = MaterialTheme.typography.labelMedium,
                        color = sazumi_color,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
