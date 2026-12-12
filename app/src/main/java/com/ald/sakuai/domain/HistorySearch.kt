package com.ald.sakuai.domain

/** A short piece of a message around the searched word; [matchStart] until [matchEnd] is the word. */
data class Snippet(val text: String, val matchStart: Int, val matchEnd: Int)

/** Up to [radius] characters either side of the first match, on one line; null if [query] is not in [text]. */
fun snippetAround(text: String, query: String, radius: Int = 40): Snippet? {
    val needle = query.trim()
    if (needle.isEmpty()) return null
    val flat = text.replace(Regex("\\s+"), " ").trim()
    val at = flat.indexOf(needle, ignoreCase = true)
    if (at < 0) return null
    val from = (at - radius).coerceAtLeast(0)
    val to = (at + needle.length + radius).coerceAtMost(flat.length)
    val before = if (from > 0) "…" else ""
    val after = if (to < flat.length) "…" else ""
    val start = before.length + (at - from)
    return Snippet(before + flat.substring(from, to) + after, start, start + needle.length)
}

enum class HistoryRange(val label: String, val days: Int?) {
    ALL("Semua", null),
    WEEK("7 hari", 7),
    MONTH("30 hari", 30),
}

/** Whether a chat last written at [updatedAt] falls in this range, counted back from [now]. */
fun HistoryRange.includes(updatedAt: Long, now: Long): Boolean =
    days == null || now - updatedAt <= days * DAY_MILLIS

private const val DAY_MILLIS = 24L * 60 * 60 * 1000
