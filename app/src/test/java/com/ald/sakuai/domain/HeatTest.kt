package com.ald.sakuai.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HeatTest {
    @Test
    fun slowsAtTheLimitAndPausesAboveIt() {
        assertEquals(Heat.NORMAL, heatOf(42.9, limit = 43, thermalStatus = 0))
        assertEquals(Heat.WARM, heatOf(43.0, limit = 43, thermalStatus = 0))
        assertEquals(Heat.HOT, heatOf(45.0, limit = 43, thermalStatus = 0))
    }

    @Test
    fun androidStatusCountsEvenWhenTheBatteryIsCool() {
        assertEquals(Heat.HOT, heatOf(35.0, limit = 43, thermalStatus = 3))
        assertEquals(Heat.NORMAL, heatOf(48.0, limit = 0, thermalStatus = 3))
        assertEquals(Heat.HOT, heatOf(35.0, limit = 0, thermalStatus = 4))
    }

    @Test
    fun phoneWithoutABatteryReadingIsNeverCalledHotOnItsOwn() {
        assertEquals(Heat.NORMAL, heatOf(null, limit = 43, thermalStatus = 0))
        assertEquals(Heat.HOT, heatOf(null, limit = 43, thermalStatus = 3))
    }
}
