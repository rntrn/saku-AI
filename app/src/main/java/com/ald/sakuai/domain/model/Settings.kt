package com.ald.sakuai.domain.model

data class Settings(
    /** Null means automatic: one thread per fast core. */
    val threads: Int? = null,
    val contextSize: Int = 4096,
    val temperature: Float = 0.7f,
    /** Battery temperature in °C at which writing slows down; 0 turns the limit off. */
    val heatLimit: Int = 43,
)
