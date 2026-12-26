package com.ald.sakuai.domain

import java.util.Calendar

data class Reminder(val triggerAt: Long, val label: String)

private val reminderRequest = Regex("""(?i)^ingatkan\s+(?:aku|saya)\s+(.+)$""")
private val timePhrase = Regex("""(?i)\bjam\s*(\d{1,2})(?:[.:](\d{2}))?\b""")
private val tomorrowWord = Regex("""(?i)\bbesok\b""")
private val leadingFiller = Regex("""(?i)^(soal|untuk|tentang)\s+""")

/**
 * A message shaped like "ingatkan aku besok jam 8 soal rapat" schedules a local notification
 * instead of being asked to the model, which has no clock or calendar of its own.
 */
fun reminderFrom(text: String, now: Long = System.currentTimeMillis()): Reminder? {
    val rest0 = reminderRequest.matchEntire(text.trim())?.groupValues?.get(1) ?: return null
    val time = timePhrase.find(rest0) ?: return null
    val hour = time.groupValues[1].toIntOrNull() ?: return null
    val minute = time.groupValues[2].toIntOrNull() ?: 0
    if (hour !in 0..23 || minute !in 0..59) return null

    val tomorrow = tomorrowWord.containsMatchIn(rest0)
    val label = rest0.replace(tomorrowWord, " ").replace(timePhrase, " ")
        .replace(leadingFiller, "").trim(' ', ',', '.', '\n')
        .ifBlank { "ini" }

    val at = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (tomorrow || timeInMillis <= now) add(Calendar.DAY_OF_MONTH, 1)
    }
    return Reminder(at.timeInMillis, label)
}
