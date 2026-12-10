package com.ald.sakuai.domain

/** Separates the model's thinking from its answer while text arrives in arbitrary pieces. */
class ThinkSplitter(
    private val startTag: String,
    private val endTag: String,
    private var thinking: Boolean,
) {
    private val reasoningText = StringBuilder()
    private val answerText = StringBuilder()
    private var pending = ""

    val reasoning: String get() = reasoningText.toString().trim()
    val answer: String get() = answerText.toString().trim()
    val isThinking: Boolean get() = thinking

    fun append(piece: String) {
        pending += piece
        while (true) {
            val tag = if (thinking) endTag else startTag
            val at = if (tag.isEmpty()) -1 else pending.indexOf(tag)
            if (at < 0) break
            current().append(pending, 0, at)
            pending = pending.substring(at + tag.length)
            thinking = !thinking
        }
        // Hold back an ending that could be the first half of a tag.
        val tag = if (thinking) endTag else startTag
        var keep = minOf(pending.length, tag.length - 1).coerceAtLeast(0)
        while (keep > 0 && !tag.startsWith(pending.takeLast(keep))) keep--
        current().append(pending, 0, pending.length - keep)
        pending = pending.takeLast(keep)
    }

    fun finish() {
        current().append(pending)
        pending = ""
    }

    private fun current() = if (thinking) reasoningText else answerText
}
