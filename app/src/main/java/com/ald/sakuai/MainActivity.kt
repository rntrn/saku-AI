package com.ald.sakuai

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ald.sakuai.data.settings.SettingsRepository
import com.ald.sakuai.domain.model.ThemeMode
import com.ald.sakuai.domain.model.isNightHour
import com.ald.sakuai.ui.SakuAiNavHost
import com.ald.sakuai.ui.theme.Saku
import com.ald.sakuai.ui.theme.SakuTheme
import com.ald.sakuai.ui.theme.paletteOf
import dagger.hilt.android.AndroidEntryPoint
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val _launch = MutableStateFlow(0L)

    /** Changes each time the app is opened from the widget, so the chat can focus its input. */
    val launch = _launch.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Colors are set before the first frame, so a light theme never flashes dark first.
        val first = settingsRepository.settings.value
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = darkFor(first.theme, systemDark, currentHour())
        Saku.palette = paletteOf(dark, first.accent)
        applyBars(dark)
        // Not after a rotation: the widget's tap was already handled.
        if (savedInstanceState == null) handle(intent)

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            val hour = rememberHour()
            val isDark = darkFor(settings.theme, isSystemInDarkTheme(), hour)
            LaunchedEffect(isDark) { applyBars(isDark) }
            val palette = remember(isDark, settings.accent) { paletteOf(isDark, settings.accent) }
            SakuTheme(palette) { SakuAiNavHost(launch) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.action == ACTION_QUICK_ASK) _launch.value = System.currentTimeMillis()
    }

    private fun applyBars(dark: Boolean) {
        val transparent = android.graphics.Color.TRANSPARENT
        val bars = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }

    companion object {
        const val ACTION_QUICK_ASK = "com.ald.sakuai.QUICK_ASK"
    }
}

private fun currentHour() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

private fun darkFor(mode: ThemeMode, systemDark: Boolean, hour: Int) = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.CLOCK -> isNightHour(hour)
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
}

/** The hour of day, checked once a minute so the clock theme switches on time. */
@Composable
private fun rememberHour(): Int {
    var hour by remember { mutableIntStateOf(currentHour()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            hour = currentHour()
        }
    }
    return hour
}
