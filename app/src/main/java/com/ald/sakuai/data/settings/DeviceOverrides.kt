package com.ald.sakuai.data.settings

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** What the user corrected about their phone, plus the speed actually measured on it. */
data class Overrides(val chipBrand: String? = null, val chipName: String? = null, val ramGb: Int? = null)

@Singleton
class DeviceOverrides @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("device", Context.MODE_PRIVATE)

    fun read() = Overrides(
        chipBrand = preferences.getString("chipBrand", null),
        chipName = preferences.getString("chipName", null)?.takeIf { it.isNotBlank() },
        ramGb = preferences.getInt("ramGb", 0).takeIf { it > 0 },
    )

    fun save(overrides: Overrides) {
        preferences.edit()
            .putString("chipBrand", overrides.chipBrand)
            .putString("chipName", overrides.chipName)
            .putInt("ramGb", overrides.ramGb ?: 0)
            .apply()
    }

    fun clear() = preferences.edit().remove("chipBrand").remove("chipName").remove("ramGb").apply()

    /** GB of model weights this phone really reads per second, from the last answer written. */
    fun measuredGbs(): Double? = preferences.getFloat("measuredGbs", 0f).takeIf { it > 0f }?.toDouble()

    fun saveMeasured(gbPerSecond: Double) {
        preferences.edit().putFloat("measuredGbs", gbPerSecond.toFloat()).apply()
    }
}
