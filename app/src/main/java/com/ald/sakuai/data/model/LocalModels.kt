package com.ald.sakuai.data.model

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.ald.sakuai.domain.InstalledModel
import com.ald.sakuai.domain.groupModels
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * GGUF files on the phone. They are used where they are:
 * the app's own folder (Android/data/com.ald.sakuai/files/models), and, if the user allows it, Download.
 */
@Singleton
class LocalModels @Inject constructor(@ApplicationContext private val context: Context) {
    val appFolder: File
        get() = (context.getExternalFilesDir("models") ?: File(context.filesDir, "models")).apply { mkdirs() }

    val downloadFolder: File
        get() = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

    /** "All files access", needed to read model files that a browser saved. */
    fun canReadDownloads(): Boolean = Environment.isExternalStorageManager()

    fun scan(): List<InstalledModel> {
        val own = appFolder.listFiles().orEmpty().toList()
        val shared = if (canReadDownloads()) downloadFolder.walkTopDown().maxDepth(3).toList() else emptyList()
        // Files outside the app folder survive uninstalling, so they are the copy to keep.
        return groupModels((own + shared).filter(::isModel)) { it.parentFile != appFolder }
    }

    fun list(): List<File> = scan().map { it.file }

    /** A model's vision encoder named [name], complete ([bytes] long when known), wherever models are kept. */
    fun findCompanion(name: String, bytes: Long?): File? {
        val own = appFolder.listFiles().orEmpty().asSequence()
        val shared = if (canReadDownloads()) downloadFolder.walkTopDown().maxDepth(3) else emptySequence()
        return (own + shared).firstOrNull { it.isFile && it.name == name && (bytes == null || it.length() == bytes) }
    }

    private val preferences = context.getSharedPreferences("models", Context.MODE_PRIVATE)

    /** The model Chat uses: the chosen file, or the first one if that is gone. */
    fun active(): File? {
        val files = list()
        // Older versions saved only the file name.
        val saved = preferences.getString("active", null)
        return files.firstOrNull { it.absolutePath == saved }
            ?: files.firstOrNull { it.name == saved?.substringAfterLast('/') }
            ?: files.firstOrNull()
    }

    fun setActive(file: File) {
        preferences.edit().putString("active", file.absolutePath).apply()
    }

    /** Removes the model and its duplicate copies. */
    fun delete(model: InstalledModel) {
        (model.copies + model.file).forEach { check(it.delete() || !it.exists()) { "File tidak bisa dihapus." } }
    }

    fun deleteCopies(model: InstalledModel) {
        model.copies.forEach { it.delete() }
    }

    /**
     * Copies a file chosen by the user into the app, unless the same model is already here.
     * [onProgress] receives bytes copied and total (or 0).
     */
    suspend fun import(uri: Uri, onProgress: (Long, Long) -> Unit): File = withContext(Dispatchers.IO) {
        var name = "model.gguf"
        var total = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = cursor.getString(it) }
                cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { total = cursor.getLong(it) }
            }
        }
        require(name.endsWith(".gguf", ignoreCase = true)) { "Pilih file berakhiran .gguf" }
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        list().firstOrNull { it.length() == total && (it.name == name || it.name == safeName) }
            ?.let { return@withContext it }
        require(total < appFolder.usableSpace) { "Ruang penyimpanan tidak cukup." }

        val partial = File(appFolder, "$safeName.part")
        try {
            val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibuka." }
            input.use { source ->
                partial.outputStream().use { target ->
                    val buffer = ByteArray(1 shl 20)
                    var copied = 0L
                    while (true) {
                        ensureActive()
                        val read = source.read(buffer)
                        if (read < 0) break
                        target.write(buffer, 0, read)
                        copied += read
                        onProgress(copied, total)
                    }
                }
            }
            val result = File(appFolder, safeName)
            check(partial.renameTo(result)) { "Gagal menyimpan file." }
            result
        } finally {
            partial.delete()
        }
    }

    private fun isModel(file: File): Boolean {
        if (!file.isFile || !file.name.endsWith(".gguf", ignoreCase = true)) return false
        // A "mmproj" file is the image part of a model, not a model by itself.
        if (file.name.contains("mmproj", ignoreCase = true)) return false
        return runCatching {
            file.inputStream().use { input -> ByteArray(4).also { input.read(it) }.decodeToString() == "GGUF" }
        }.getOrDefault(false)
    }
}
