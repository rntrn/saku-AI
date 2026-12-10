package com.ald.sakuai.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelFilesTest {
    @get:Rule val folder = TemporaryFolder()

    private fun file(path: String, bytes: Int): File =
        File(folder.root, path).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(bytes))
        }

    @Test
    fun sameModelInTwoPlacesIsShownOnceAndKeepsTheDownloadCopy() {
        val own = file("app/Qwen.gguf", 10)
        val download = file("Download/Qwen.gguf", 10)
        val again = file("Download/Qwen (1).gguf", 10)

        val found = groupModels(listOf(own, again, download)) { it.parentFile?.name == "Download" }.single()

        assertEquals(download, found.file)
        assertEquals(setOf(own, again), found.copies.toSet())
        assertEquals(20L, found.wastedBytes)
    }

    @Test
    fun differentSizeOrNameIsADifferentModel() {
        val files = listOf(file("a/model-2b.gguf", 10), file("b/model-2b.gguf", 11), file("a/model-4b.gguf", 10))
        assertEquals(3, groupModels(files) { true }.size)
    }
}
