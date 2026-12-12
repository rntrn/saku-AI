package com.ald.sakuai

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.ald.sakuai.ui.lock.AppLock
import com.ald.sakuai.ui.lock.LockScreen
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

    /** The lock screen covers the app; the app stays underneath so nothing in progress is lost. */
    private var locked by androidx.compose.runtime.mutableStateOf(false)
    private var lockAttempt by mutableIntStateOf(0)
    /** When the app went out of sight (elapsed realtime); 0 while it is in sight. */
    private var hiddenAt = 0L
    /** A widget tap that arrived while locked: handled once unlocked, so the keyboard never opens over the lock. */
    private var pendingAsk = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Colors are set before the first frame, so a light theme never flashes dark first.
        val first = settingsRepository.settings.value
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = darkFor(first.theme, systemDark, currentHour())
        Saku.palette = paletteOf(dark, first.accent)
        applyBars(dark)
        hiddenAt = savedInstanceState?.getLong(KEY_HIDDEN_AT) ?: 0L
        val wasUnlocked = savedInstanceState?.getBoolean(KEY_UNLOCKED) == true
        // A rotation keeps it open; a fresh start, or coming back after a long time, locks.
        locked = first.appLock && !(wasUnlocked && !lockExpired())
        // Not after a rotation: the widget's tap was already handled.
        if (savedInstanceState == null) handle(intent)

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            val hour = rememberHour()
            val isDark = darkFor(settings.theme, isSystemInDarkTheme(), hour)
            LaunchedEffect(isDark) { applyBars(isDark) }
            val palette = remember(isDark, settings.accent) { paletteOf(isDark, settings.accent) }
            LaunchedEffect(settings.appLock) {
                if (!settings.appLock) unlocked()
                // Keeps chats out of the recent-apps preview while the lock is on.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(!settings.appLock)
            }
            SakuTheme(palette) {
                Box(Modifier.fillMaxSize()) {
                    // Hidden from screen readers too while locked.
                    Box(if (locked) Modifier.clearAndSetSemantics { } else Modifier) { SakuAiNavHost(launch) }
                    if (locked) LockScreen(lockAttempt, ::unlock)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (settingsRepository.settings.value.appLock && lockExpired() && !locked) {
            locked = true
            lockAttempt++
        }
        hiddenAt = 0L
    }

    override fun onStop() {
        super.onStop()
        // Rotating, or showing the unlock prompt's PIN screen, is not leaving the app.
        if (!isChangingConfigurations && !AppLock.prompting) hiddenAt = SystemClock.elapsedRealtime()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_UNLOCKED, !locked)
        outState.putLong(KEY_HIDDEN_AT, hiddenAt)
    }

    private fun lockExpired() = hiddenAt > 0L && SystemClock.elapsedRealtime() - hiddenAt >= AppLock.GRACE_MILLIS

    private fun unlock() {
        if (AppLock.prompting) return
        // The phone's own screen lock was removed: there is nothing left to ask for.
        if (!AppLock.available(this)) {
            unlocked()
            return
        }
        AppLock.authenticate(this, "Buka Saku AI", onSuccess = ::unlocked)
    }

    private fun unlocked() {
        locked = false
        if (pendingAsk > 0L) {
            _launch.value = pendingAsk
            pendingAsk = 0L
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.action != ACTION_QUICK_ASK) return
        if (locked) pendingAsk = System.currentTimeMillis() else _launch.value = System.currentTimeMillis()
    }

    private fun applyBars(dark: Boolean) {
        val transparent = android.graphics.Color.TRANSPARENT
        val bars = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }

    companion object {
        const val ACTION_QUICK_ASK = "com.ald.sakuai.QUICK_ASK"
        private const val KEY_UNLOCKED = "unlocked"
        private const val KEY_HIDDEN_AT = "hiddenAt"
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
