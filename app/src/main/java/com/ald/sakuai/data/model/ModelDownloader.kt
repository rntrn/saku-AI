package com.ald.sakuai.data.model

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.ald.sakuai.domain.model.ModelInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

sealed interface DownloadStatus {
    data class Running(val bytes: Long, val waiting: Boolean) : DownloadStatus
    /** Downloaded but not checked yet; see [ModelDownloader.finish]. */
    data object Downloaded : DownloadStatus
    data class Failed(val message: String) : DownloadStatus
}

/**
 * One model download at a time, done by Android's DownloadManager so it continues
 * when the app is closed. The file only gets its .gguf name after the checksum matches.
 */
@Singleton
class ModelDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val models: LocalModels,
) {
    private val manager = context.getSystemService(DownloadManager::class.java)
    private val preferences = context.getSharedPreferences("download", Context.MODE_PRIVATE)

    /** Id of the model being downloaded, or null. */
    val modelId: String? get() = preferences.getString("model", null)

    /** Path of the model to delete once the download succeeds, or null. */
    val replaces: String? get() = preferences.getString("replaces", null)

    /** "main" for the model file itself, "mmproj" for its vision encoder (downloaded right after). */
    val stage: String get() = preferences.getString("stage", "main") ?: "main"

    fun start(model: ModelInfo, replaces: File?, stage: String = "main") {
        check(modelId == null) { "Tunggu unduhan sebelumnya selesai." }
        val url = requireNotNull(model.url)
        val name = requireNotNull(model.file)
        // In Download the file survives uninstalling the app, so it never has to be downloaded again.
        val shared = models.canReadDownloads()
        val folder = if (shared) File(models.downloadFolder, SUBFOLDER).apply { mkdirs() } else models.appFolder
        require(folder.usableSpace > (model.bytes ?: 0L) + SPARE_BYTES) {
            "Ruang penyimpanan tidak cukup. Hapus model atau file lain dulu."
        }
        File(folder, "$name.part").delete()

        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(model.name)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        if (shared) {
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$SUBFOLDER/$name.part")
        } else {
            request.setDestinationInExternalFilesDir(context, "models", "$name.part")
        }
        preferences.edit()
            .putLong("id", manager.enqueue(request))
            .putString("model", model.id)
            .putString("replaces", replaces?.absolutePath)
            .putString("stage", stage)
            .apply()
    }

    /** Null when there is no download. */
    fun status(): DownloadStatus? {
        if (modelId == null) return null
        query()?.use { cursor ->
            if (cursor.moveToFirst()) {
                fun long(column: String) = cursor.getLong(cursor.getColumnIndexOrThrow(column))
                return when (long(DownloadManager.COLUMN_STATUS).toInt()) {
                    DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.Downloaded
                    DownloadManager.STATUS_FAILED -> DownloadStatus.Failed(
                        "Unduhan gagal (kode ${long(DownloadManager.COLUMN_REASON)}).",
                    )
                    else -> DownloadStatus.Running(
                        long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR).coerceAtLeast(0),
                        long(DownloadManager.COLUMN_STATUS).toInt() == DownloadManager.STATUS_PAUSED,
                    )
                }
            }
        }
        return DownloadStatus.Failed("Unduhan dibatalkan.")
    }

    /** Checks the downloaded file and gives it its final name. */
    suspend fun finish(model: ModelInfo, onProgress: (Long) -> Unit): File = withContext(Dispatchers.IO) {
        val partial = requireNotNull(downloadedFile()) { "File unduhan tidak ditemukan." }
        val digest = MessageDigest.getInstance("SHA-256")
        partial.inputStream().use { input ->
            val buffer = ByteArray(1 shl 20)
            var done = 0L
            while (true) {
                ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
                done += read
                onProgress(done)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        check(model.sha256 == null || actual == model.sha256) { "File unduhan rusak. Coba unduh lagi." }
        val result = File(partial.parentFile, requireNotNull(model.file))
        check(partial.renameTo(result)) { "Gagal menyimpan file." }
        clear()
        result
    }

    /** Stops the download and removes the unfinished file. */
    fun cancel() {
        val id = preferences.getLong("id", -1)
        if (id >= 0) manager.remove(id)
        preferences.edit().clear().apply()
    }

    /** Forgets a finished download without deleting its file. */
    private fun clear() {
        preferences.edit().clear().apply()
    }

    private fun query() = preferences.getLong("id", -1).takeIf { it >= 0 }
        ?.let { manager.query(DownloadManager.Query().setFilterById(it)) }

    private fun downloadedFile(): File? = query()?.use { cursor ->
        if (!cursor.moveToFirst()) return null
        val uri = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)) ?: return null
        Uri.parse(uri).path?.let(::File)?.takeIf { it.isFile }
    }

    private companion object {
        const val SUBFOLDER = "SakuAI"
        const val SPARE_BYTES = 300_000_000L
    }
}
