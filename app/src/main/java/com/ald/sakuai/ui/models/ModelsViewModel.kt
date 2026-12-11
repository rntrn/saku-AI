package com.ald.sakuai.ui.models

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ald.sakuai.data.model.CatalogRepository
import com.ald.sakuai.data.model.DownloadStatus
import com.ald.sakuai.data.model.LocalModels
import com.ald.sakuai.data.model.ModelDownloader
import com.ald.sakuai.domain.InstalledModel
import com.ald.sakuai.domain.model.ModelInfo
import com.ald.sakuai.engine.LlmEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Download(val model: ModelInfo, val percent: Int, val status: String)

data class ModelsState(
    val installed: List<InstalledModel> = emptyList(),
    val activePath: String? = null,
    val canReadDownloads: Boolean = false,
    val catalog: List<ModelInfo> = emptyList(),
    val download: Download? = null,
    /** Progress or problem from the last action. */
    val message: String? = null,
    /** Catalog ids of models that can read photos but whose vision part is not on the phone yet. */
    val photoMissing: Set<String> = emptySet(),
) {
    val active: InstalledModel? get() = installed.firstOrNull { it.file.absolutePath == activePath }

    /** The copy of a catalog model that is already on the phone, so it is never downloaded twice. */
    fun find(model: ModelInfo): InstalledModel? = installed.firstOrNull { it.bytes == model.bytes }

    fun name(installed: InstalledModel): String =
        catalog.firstOrNull { it.bytes == installed.bytes }?.name ?: installed.file.nameWithoutExtension
}

/** Shared by the recommendation and model screens: what is on the phone, and the one download. */
@HiltViewModel
class ModelsViewModel @Inject constructor(
    private val models: LocalModels,
    private val downloader: ModelDownloader,
    private val engine: LlmEngine,
    catalog: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ModelsState(catalog = catalog.models))
    val state = _state.asStateFlow()

    private var watching: Job? = null
    private var importing: Job? = null

    init {
        refresh()
    }

    /** Scans again; call when a screen appears, since files may have changed outside the app. */
    fun refresh() {
        _state.update {
            it.copy(
                installed = models.scan(),
                activePath = models.active()?.absolutePath,
                canReadDownloads = models.canReadDownloads(),
                photoMissing = it.catalog.filter(::needsMmproj).map(ModelInfo::id).toSet(),
            )
        }
        watch()
    }

    fun use(model: InstalledModel) {
        models.setActive(model.file)
        _state.update { it.copy(activePath = model.file.absolutePath, message = null) }
    }

    fun delete(model: InstalledModel) = attempt {
        release(model.file)
        models.delete(model)
    }

    fun deleteCopies(model: InstalledModel) = attempt {
        model.copies.forEach(::release)
        models.deleteCopies(model)
    }

    /** With [replaceActive] the model in use is deleted after the new one has arrived. */
    fun download(model: ModelInfo, replaceActive: Boolean = false) = attempt {
        val existing = _state.value.find(model)
        if (existing != null) {
            use(existing)
        } else {
            downloader.start(model, _state.value.active?.file.takeIf { replaceActive })
        }
    }

    /** For a model already on the phone (e.g. from before photos were supported): fetch only its vision part. */
    fun downloadPhotoPart(model: ModelInfo) = attempt {
        if (needsMmproj(model)) downloader.start(model.asMmproj(), replaces = null, stage = "mmproj")
    }

    private fun needsMmproj(model: ModelInfo): Boolean {
        val name = model.mmprojFile ?: return false
        return model.mmprojUrl != null && models.findCompanion(name, model.mmprojBytes) == null
    }

    fun cancelDownload() {
        watching?.cancel()
        downloader.cancel()
        _state.update { it.copy(download = null, message = null) }
    }

    fun import(uri: Uri) {
        if (importing?.isActive == true) return
        importing = viewModelScope.launch {
            try {
                var lastPercent = -1L
                val file = models.import(uri) { copied, total ->
                    val percent = if (total > 0) copied * 100 / total else -1
                    if (percent != lastPercent) {
                        lastPercent = percent
                        _state.update { it.copy(message = "Menyalin file… $percent%") }
                    }
                }
                models.setActive(file)
                refresh()
                _state.update { it.copy(message = "${file.name} siap dipakai.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "Gagal menambah file.") }
            }
        }
    }

    private fun attempt(action: () -> Unit) {
        _state.update { it.copy(message = null) }
        try {
            action()
        } catch (e: Exception) {
            _state.update { it.copy(message = e.message ?: "Terjadi kesalahan.") }
        }
        refresh()
    }

    private fun release(file: File) {
        if (engine.loaded?.path == file.absolutePath) engine.unload()
    }

    private fun watch() {
        if (watching?.isActive == true) return
        val baseModel = _state.value.catalog.firstOrNull { it.id == downloader.modelId } ?: return
        fun currentModel() = if (downloader.stage == "mmproj") baseModel.asMmproj() else baseModel
        fun show(bytes: Long, status: String) {
            val model = currentModel()
            val total = model.bytes ?: 1L
            _state.update { it.copy(download = Download(model, (bytes * 100 / total).toInt().coerceIn(0, 100), status)) }
        }

        watching = viewModelScope.launch {
            try {
                while (true) {
                    when (val status = downloader.status()) {
                        null -> break
                        is DownloadStatus.Running -> show(
                            status.bytes,
                            if (status.waiting) "Menunggu jaringan…" else "Mengunduh",
                        )
                        is DownloadStatus.Failed -> error(status.message)
                        DownloadStatus.Downloaded -> {
                            val stage = downloader.stage
                            val model = currentModel()
                            val total = model.bytes ?: 1L
                            val replaced = downloader.replaces
                            var lastPercent = -1L
                            val file = downloader.finish(model) { done ->
                                val percent = done * 100 / total
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    show(done, "Memeriksa file")
                                }
                            }
                            if (stage == "main") {
                                models.setActive(file)
                                models.scan().firstOrNull { it.file.absolutePath == replaced }?.let {
                                    release(it.file)
                                    models.delete(it)
                                }
                                if (needsMmproj(baseModel)) {
                                    downloader.start(baseModel.asMmproj(), replaces = null, stage = "mmproj")
                                    continue
                                }
                            }
                            break
                        }
                    }
                    delay(700)
                }
                _state.update { it.copy(download = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                downloader.cancel()
                _state.update { it.copy(download = null, message = e.message) }
            }
            _state.update {
                it.copy(installed = models.scan(), activePath = models.active()?.absolutePath)
            }
        }
    }
}
