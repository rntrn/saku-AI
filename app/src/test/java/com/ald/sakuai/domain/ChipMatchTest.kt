package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChipClass
import com.ald.sakuai.domain.model.ChipInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChipMatchTest {
    private val chips = listOf(
        ChipInfo("Dimensity 6080", "MediaTek", ChipClass.MID, 17.1, listOf("MT6835")),
        ChipInfo("Snapdragon 8 Elite", "Snapdragon", ChipClass.FLAGSHIP, 84.8, listOf("SM8750")),
    )

    @Test
    fun findsTheChipByItsCodeOrItsName() {
        assertEquals("Dimensity 6080", matchChip("MT6835", chips)?.name)
        assertEquals("Dimensity 6080", matchChip("mt6835", chips)?.name)
        assertEquals("Dimensity 6080", matchChip("Dimensity 6080", chips)?.name)
        assertEquals("Snapdragon 8 Elite", matchChip("Qualcomm Snapdragon 8 Elite", chips)?.name)
    }

    @Test
    fun saysNothingRatherThanGuessWrong() {
        assertNull(matchChip("", chips))
        assertNull(matchChip("unknown", chips))
        assertNull(matchChip("MT9999", chips))
    }

    @Test
    fun unknownChipGetsASafeEstimate() {
        val cheap = estimateChip("MT9999", "Mediatek", maxFrequencyKhz = 2_000_000, ramGb = 4)
        assertEquals(ChipClass.MID, cheap.chipClass)
        assertEquals("MediaTek", cheap.brand)

        val fast = estimateChip("SM9999", "QTI", maxFrequencyKhz = 3_200_000, ramGb = 12)
        assertEquals(ChipClass.FLAGSHIP, fast.chipClass)
        assertEquals("Snapdragon", fast.brand)

        // A fast core with little memory is not a flagship phone for this purpose.
        assertEquals(ChipClass.MID, estimateChip("X", "", 3_200_000, ramGb = 6).chipClass)
    }
}
