package com.ald.sakuai.data.model

import android.content.Context
import com.ald.sakuai.BuildConfig
import com.ald.sakuai.domain.model.ChipInfo
import com.ald.sakuai.domain.model.ModelInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Singleton
class CatalogRepository @Inject constructor(@ApplicationContext private val context: Context) {
    /** Google Play does not allow AI made to skip safety limits, so that build hides uncensored models. */
    val models: List<ModelInfo> by lazy {
        Json.decodeFromString<List<ModelInfo>>(read("models.json"))
            .filterNot { BuildConfig.PLAY && "uncensored" in it.id }
    }
    val chipsets: List<ChipInfo> by lazy { Json.decodeFromString(read("chipsets.json")) }

    private fun read(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
}
