package com.ald.sakuai.data.model

import android.content.Context
import com.ald.sakuai.domain.model.ChipInfo
import com.ald.sakuai.domain.model.ModelInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Singleton
class CatalogRepository @Inject constructor(@ApplicationContext private val context: Context) {
    val models: List<ModelInfo> by lazy { Json.decodeFromString(read("models.json")) }
    val chipsets: List<ChipInfo> by lazy { Json.decodeFromString(read("chipsets.json")) }

    private fun read(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
}
