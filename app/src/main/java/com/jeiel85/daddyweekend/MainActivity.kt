package com.jeiel85.daddyweekend

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.jeiel85.daddyweekend.data.ThemeMode
import com.jeiel85.daddyweekend.ui.screens.AppScreen
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.ui.theme.WeekendTheme
import com.jeiel85.daddyweekend.viewmodel.Request
import com.jeiel85.daddyweekend.viewmodel.WeekendViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: WeekendViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) receive(intent)
        // 보고 있는 동안 시간표가 지금 시각을 따라간다.
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { while (true) { vm.refresh(); delay(TICK) } } }
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            WeekendTheme(dark) {
                CompositionLocalProvider(LocalContentColor provides LocalInk.current.ink) {
                    Box(Modifier.fillMaxSize().background(LocalInk.current.paper)) { AppScreen(vm) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent?) {
        vm.request.value = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let { Request.Shared(it.take(MAX_SHARED)) }
            ACTION_COURSE -> Request.Open(intent.getLongExtra(EXTRA_ID, 0))
            ACTION_PICK -> Request.Pick
            else -> null
        } ?: return
    }

    companion object {
        const val ACTION_COURSE = "com.jeiel85.daddyweekend.COURSE"
        const val ACTION_PICK = "com.jeiel85.daddyweekend.PICK"
        const val EXTRA_ID = "id"
        private const val MAX_SHARED = 4000
        private const val TICK = 15_000L
    }
}
