package com.ald.sakuai.domain.model

data class Settings(
    /** Null means automatic: one thread per fast core. */
    val threads: Int? = null,
    val contextSize: Int = 4096,
    val temperature: Float = 0.7f,
    /** Battery temperature in °C at which writing slows down; 0 turns the limit off. */
    val heatLimit: Int = 43,
    val readAloud: Boolean = false,
    /** Lets speech recognition fall back to the phone's online service when on-device is missing. */
    val onlineSpeech: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.VIOLET,
    /** Asks for the phone's fingerprint, face or screen lock before the app shows anything. */
    val appLock: Boolean = false,
    /** Lets the chat fetch a web page or search news; off by default, since chat is otherwise offline. */
    val webBrowsing: Boolean = false,
)

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti HP"),
    /** Dark from 18.00 to 06.00. */
    CLOCK("Ikuti jam"),
    DARK("Gelap"),
    LIGHT("Terang"),
}

enum class Accent(val label: String) {
    VIOLET("Sakura"),
    BLUE("Biru"),
    GREEN("Hijau"),
    ORANGE("Jingga"),
    PINK("Merah muda"),
}

/** Whether the clock-based theme is dark at [hour] (0–23). */
fun isNightHour(hour: Int): Boolean = hour >= 18 || hour < 6
