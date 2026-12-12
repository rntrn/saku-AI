package com.ald.sakuai.data.settings

import android.content.Context
import com.ald.sakuai.domain.model.Accent
import com.ald.sakuai.domain.model.Settings
import com.ald.sakuai.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings = _settings.asStateFlow()

    fun save(settings: Settings) {
        preferences.edit()
            .putInt("threads", settings.threads ?: 0)
            .putInt("context", settings.contextSize)
            .putFloat("temperature", settings.temperature)
            .putInt("heatLimit", settings.heatLimit)
            .putBoolean("readAloud", settings.readAloud)
            .putBoolean("onlineSpeech", settings.onlineSpeech)
            .putString("theme", settings.theme.name)
            .putString("accent", settings.accent.name)
            .putBoolean("appLock", settings.appLock)
            .putBoolean("webBrowsing", settings.webBrowsing)
            .apply()
        _settings.value = settings
    }

    private fun read(): Settings {
        val default = Settings()
        return Settings(
            threads = preferences.getInt("threads", 0).takeIf { it > 0 },
            contextSize = preferences.getInt("context", default.contextSize),
            temperature = preferences.getFloat("temperature", default.temperature),
            heatLimit = preferences.getInt("heatLimit", default.heatLimit),
            readAloud = preferences.getBoolean("readAloud", default.readAloud),
            onlineSpeech = preferences.getBoolean("onlineSpeech", default.onlineSpeech),
            theme = ThemeMode.entries.firstOrNull { it.name == preferences.getString("theme", null) } ?: default.theme,
            accent = Accent.entries.firstOrNull { it.name == preferences.getString("accent", null) } ?: default.accent,
            appLock = preferences.getBoolean("appLock", default.appLock),
            webBrowsing = preferences.getBoolean("webBrowsing", default.webBrowsing),
        )
    }
}
