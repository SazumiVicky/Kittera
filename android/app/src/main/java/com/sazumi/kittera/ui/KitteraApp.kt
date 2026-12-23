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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay

private enum class Tab(val sazumi_screen: Screen, val sazumi_label: String, @param:DrawableRes val sazumi_icon: Int) {
    Home(Screen.Home, "Home", R.drawable.ic_home),
    History(Screen.History, "History", R.drawable.ic_history),
    About(Screen.About, "About", R.drawable.ic_info)
}

private fun Screen.isTab() = Tab.entries.any { it.sazumi_screen == this }

@Composable
fun KitteraApp(sazumi_model: KitteraViewModel) {
    val sazumi_state by sazumi_model.sazumi_state.collectAsStateWithLifecycle()
    val sazumi_context = LocalContext.current
    val sazumi_owner = LocalLifecycleOwner.current
    val sazumi_picker = rememberLauncherForActivityResult(PickVisualMedia()) { sazumi_uri ->
        if (sazumi_uri != null) sazumi_model.openMedia(sazumi_uri)
    }
    val sazumi_screen = sazumi_state.sazumi_screen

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

    val sazumi_drift = animateFloatAsState(
        targetValue = (2.5f - sazumi_screen.ordinal) * 0.04f,
        animationSpec = tween(900, easing = sazumi_ease),
        label = "drift"
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sazumi_rail = maxWidth > maxHeight && maxWidth >= 600.dp
        Aurora { sazumi_drift.value }
        CompositionLocalProvider(LocalRail provides sazumi_rail) {
            AnimatedContent(
                targetState = sazumi_screen,
                transitionSpec = {
                    val sazumi_side = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(520, easing = sazumi_ease)) { sazumi_side * it / 6 } +
                        scaleIn(tween(520, easing = sazumi_ease), initialScale = 0.96f) +
                        fadeIn(tween(260, delayMillis = 40))) togetherWith
                        (slideOutHorizontally(tween(320)) { -sazumi_side * it / 10 } +
                            scaleOut(tween(320), targetScale = 0.97f) +
                            fadeOut(tween(160)))
                },
                label = "screen"
            ) { sazumi_target ->
                Box(
                    Modifier.padding(start = if (sazumi_rail && sazumi_target.isTab()) 92.dp else 0.dp)
                ) {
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
        }

        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(sazumi_status_shade)
        )

        AnimatedVisibility(
            visible = sazumi_screen.isTab(),
            modifier = Modifier.align(if (sazumi_rail) Alignment.CenterStart else Alignment.BottomCenter),
            enter = if (sazumi_rail) {
                slideInHorizontally(tween(450, easing = sazumi_ease)) { -it }
            } else {
                slideInVertically(tween(450, easing = sazumi_ease)) { it }
            },
            exit = if (sazumi_rail) {
                slideOutHorizontally(tween(280)) { -it }
            } else {
                slideOutVertically(tween(280)) { it }
            }
        ) {
            if (sazumi_rail) {
                GlassRail(sazumi_screen, sazumi_model::show)
            } else {
                GlassBar(sazumi_screen, sazumi_model::show)
            }
        }

        GlassSheet(
            sazumi_visible = sazumi_state.sazumi_notice,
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
private fun GlassBar(sazumi_current: Screen, sazumi_on_select: (Screen) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glass()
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
                .slidingThumb(tabIndex(sazumi_current), Tab.entries.size, sazumi_thumb, 28.dp)
                .selectableGroup()
        ) {
            Tab.entries.forEach { sazumi_tab ->
                TabItem(
                    sazumi_tab,
                    sazumi_tab.sazumi_screen == sazumi_current,
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    sazumi_on_select
                )
            }
        }
    }
}

@Composable
private fun GlassRail(sazumi_current: Screen, sazumi_on_select: (Screen) -> Unit) {
    Column(
        Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
            .padding(start = 12.dp)
            .glass(sazumi_floating = true)
            .padding(8.dp)
            .width(72.dp)
            .slidingThumb(tabIndex(sazumi_current), Tab.entries.size, sazumi_thumb, 26.dp, sazumi_vertical = true)
            .selectableGroup()
    ) {
        Tab.entries.forEach { sazumi_tab ->
            TabItem(
                sazumi_tab,
                sazumi_tab.sazumi_screen == sazumi_current,
                Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                sazumi_on_select
            )
        }
    }
}

private val sazumi_status_shade = Brush.verticalGradient(
    0f to sazumi_ink,
    0.6f to sazumi_ink.copy(alpha = 0.86f),
    1f to sazumi_ink.copy(alpha = 0f)
)

private val sazumi_thumb = Color.White.copy(alpha = 0.12f)

private fun tabIndex(sazumi_screen: Screen) =
    Tab.entries.indexOfFirst { it.sazumi_screen == sazumi_screen }.coerceAtLeast(0)

@Composable
private fun TabItem(
    sazumi_tab: Tab,
    sazumi_selected: Boolean,
    sazumi_modifier: Modifier,
    sazumi_on_select: (Screen) -> Unit
) {
    val sazumi_color by animateColorAsState(
        targetValue = if (sazumi_selected) sazumi_ginger else sazumi_text,
        animationSpec = tween(250),
        label = "tab"
    )
    val sazumi_scale = animateFloatAsState(
        targetValue = if (sazumi_selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "icon"
    )
    Column(
        modifier = sazumi_modifier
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
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = sazumi_scale.value
                    scaleY = sazumi_scale.value
                }
        )
        Text(
            text = sazumi_tab.sazumi_label,
            style = MaterialTheme.typography.labelMedium,
            color = sazumi_color,
            maxLines = 1
        )
    }
}
