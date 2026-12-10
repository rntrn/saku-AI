package com.ald.sakuai.domain

sealed interface Segment {
    data class Text(val text: String) : Segment
    data class Code(val language: String, val code: String) : Segment
}

/** Splits an answer at ``` fences. A block still being written is already shown as code. */
fun segments(markdown: String): List<Segment> {
    val result = mutableListOf<Segment>()
    val lines = mutableListOf<String>()
    var language: String? = null // non-null while inside a code block

    fun flush() {
        val body = lines.joinToString("\n")
        val code = language
        if (code != null) {
            result += Segment.Code(code, body)
        } else if (body.isNotBlank()) {
            result += Segment.Text(body.trim())
        }
        lines.clear()
    }

    for (line in markdown.lines()) {
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            flush()
            language = if (language == null) trimmed.removePrefix("```").trim() else null
        } else {
            lines += line
        }
    }
    flush()
    return result
}
