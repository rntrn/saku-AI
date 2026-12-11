package com.ald.sakuai.device

import com.ald.sakuai.domain.model.ChipClass
import com.ald.sakuai.domain.model.ChipInfo
import com.ald.sakuai.domain.model.DeviceProfile
import com.ald.sakuai.domain.model.Fit
import com.ald.sakuai.domain.model.ModelInfo
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelAdvisorTest {
    private val advisor = ModelAdvisor()

    // Unit tests run with the app module as working directory, so this reads the shipped assets.
    private val catalog: List<ModelInfo> = Json.decodeFromString(File("src/main/assets/models.json").readText())

    private fun phone(ram: Int, chip: ChipClass = ChipClass.MID, bandwidth: Double = 17.1) =
        DeviceProfile("test", "test", "test", chip, bandwidth, ram)

    private fun model(id: String) = catalog.first { it.id == id }

    @Test
    fun recommendationFollowsDesignTable() {
        val mid = mapOf(4 to "0.8b", 6 to "2b", 8 to "2b", 12 to "4b", 16 to "4b")
        val flagship = mapOf(4 to "0.8b", 6 to "2b", 8 to "4b", 12 to "9b", 16 to "9b")
        mid.forEach { (ram, size) ->
            assertEquals("mid $ram GB", "qwen3.5-$size-q4", advisor.recommend(phone(ram), catalog).id)
        }
        flagship.forEach { (ram, size) ->
            assertEquals("flagship $ram GB", "qwen3.5-$size-q4", advisor.recommend(phone(ram, ChipClass.FLAGSHIP), catalog).id)
        }
    }

    @Test
    fun povaLabelsMatchDesign() {
        val pova = phone(12)
        assertEquals(Fit.GOOD, advisor.fit(model("qwen3.5-4b-q4"), pova))
        assertEquals(Fit.HEAVY, advisor.fit(model("qwen3.5-9b-q4"), pova))
    }

    @Test
    fun nineBillionDoesNotFitSmallPhone() {
        assertEquals(Fit.TOO_BIG, advisor.fit(model("qwen3.5-9b-q4"), phone(8)))
    }

    @Test
    fun povaSpeedEstimateIsAboutFourTokens() {
        assertEquals(4.3, advisor.tokensPerSecond(model("qwen3.5-4b-q4"), phone(12)), 0.1)
    }

    @Test
    fun visionPartsAreCompleteAndNeverShareAName() {
        catalog.filter { it.mmprojFile != null }.forEach {
            assertEquals("${it.id} mmproj fields", true, it.mmprojBytes != null && it.mmprojUrl != null && it.mmprojSha256?.length == 64)
        }
        // Every file lands in the same folder, so two entries with one name would overwrite each other.
        val names = catalog.flatMap { listOfNotNull(it.file, it.mmprojFile) }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun chipsetFileParses() {
        val chips: List<ChipInfo> = Json.decodeFromString(File("src/main/assets/chipsets.json").readText())
        assertEquals(ChipClass.MID, chips.first { it.name == "Dimensity 6080" }.chipClass)
    }
}
