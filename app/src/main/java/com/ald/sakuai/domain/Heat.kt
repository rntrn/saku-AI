package com.ald.sakuai.domain

/** WARM: write with fewer threads. HOT: pause until it cools. */
enum class Heat { NORMAL, WARM, HOT }

/** Android's PowerManager.THERMAL_STATUS_* values. */
private const val STATUS_SEVERE = 3
private const val STATUS_CRITICAL = 4

/** Degrees above the limit at which writing pauses instead of only slowing down. */
private const val PAUSE_MARGIN = 2

/** [batteryCelsius] is null when the phone does not report it; then only [thermalStatus] counts. */
fun heatOf(batteryCelsius: Double?, limit: Int, thermalStatus: Int): Heat = when {
    // Even with the limit turned off, a phone in this state is about to shut things down itself.
    thermalStatus >= STATUS_CRITICAL -> Heat.HOT
    limit <= 0 -> Heat.NORMAL
    thermalStatus >= STATUS_SEVERE || (batteryCelsius ?: 0.0) >= limit + PAUSE_MARGIN -> Heat.HOT
    (batteryCelsius ?: 0.0) >= limit -> Heat.WARM
    else -> Heat.NORMAL
}
