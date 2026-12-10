package com.ald.sakuai.domain

import java.io.File

/**
 * A model on the phone. [copies] are other files with the same content, wasting space.
 * [shared] means the file is outside the app's folder, so it survives uninstalling.
 */
data class InstalledModel(val file: File, val copies: List<File> = emptyList(), val shared: Boolean = false) {
    val bytes: Long get() = file.length()
    val wastedBytes: Long get() = copies.sumOf { it.length() }
}

/** "x (1).gguf" and "x-1.gguf", as browsers and Android name a second download, are still "x.gguf". */
private val copySuffix = Regex("""(\s*\(\d+\)|_+\d+_|-\d)(?=\.gguf$)""")

private fun key(file: File) = copySuffix.replace(file.name.lowercase(), "") to file.length()

/** Shows each model once. [preferred] copies are kept first, then the shortest name. */
fun groupModels(files: List<File>, preferred: (File) -> Boolean): List<InstalledModel> =
    files.distinctBy { it.absolutePath }
        .groupBy(::key)
        .values
        .map { same ->
            val sorted = same.sortedWith(compareBy<File>({ !preferred(it) }, { it.name.length }, { it.absolutePath }))
            InstalledModel(sorted.first(), sorted.drop(1), preferred(sorted.first()))
        }
        .sortedBy { it.file.name.lowercase() }
