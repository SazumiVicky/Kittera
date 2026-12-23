package com.sazumi.kittera

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import com.sazumi.kittera.ui.KitteraApp
import com.sazumi.kittera.ui.KitteraTheme

class MainActivity : ComponentActivity() {
    private val sazumi_model: KitteraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (savedInstanceState == null) openShared(intent)
        setContent {
            KitteraTheme {
                KitteraApp(sazumi_model)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openShared(intent)
    }

    private fun openShared(sazumi_intent: Intent) {
        if (sazumi_intent.action != Intent.ACTION_SEND) return
        if (sazumi_intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        IntentCompat.getParcelableExtra(sazumi_intent, Intent.EXTRA_STREAM, Uri::class.java)
            ?.let(sazumi_model::openMedia)
    }
}
