package com.ald.sakuai.domain

/** One-tap instructions above the message box. They only fill the box; the user still sends. */
enum class QuickAction(val label: String) {
    SUMMARIZE("Ringkas"),
    TRANSLATE("Terjemahkan"),
    FIX("Perbaiki tulisan"),
    DESCRIBE_PHOTO("Jelaskan foto"),
    /** "Kamera translate": reads text in a photo (menu, sign, document) and translates it. */
    TRANSLATE_PHOTO("Terjemahkan foto"),
    /** "Mode belajar": a photo of a problem gets worked steps, not just the final answer. */
    EXPLAIN_STEPS("Jelaskan langkah"),
    /** Two or more photos attached (e.g. before/after) get compared instead of described alone. */
    COMPARE_PHOTOS("Bandingkan foto"),
}

/** Photos are answered without chat history, so only what makes sense for a photo is offered. */
fun quickActions(hasPhotos: Boolean, photoCount: Int = 0): List<QuickAction> =
    if (hasPhotos) {
        listOfNotNull(
            QuickAction.DESCRIBE_PHOTO,
            QuickAction.EXPLAIN_STEPS,
            QuickAction.TRANSLATE_PHOTO,
            QuickAction.COMPARE_PHOTOS.takeIf { photoCount >= 2 },
        )
    } else {
        listOf(QuickAction.SUMMARIZE, QuickAction.TRANSLATE, QuickAction.FIX, QuickAction.EXPLAIN_STEPS)
    }

private fun instruction(action: QuickAction, subject: String): String = when (action) {
    QuickAction.SUMMARIZE -> "Ringkas $subject dalam poin-poin singkat"
    QuickAction.TRANSLATE ->
        "Terjemahkan $subject ke bahasa Inggris (bila sudah bahasa Inggris, terjemahkan ke bahasa Indonesia)"
    QuickAction.FIX ->
        "Perbaiki ejaan dan tata bahasa $subject tanpa mengubah maksudnya. Tulis hanya hasil perbaikannya"
    QuickAction.DESCRIBE_PHOTO -> "Jelaskan $subject secara rinci"
    QuickAction.TRANSLATE_PHOTO ->
        "Baca semua teks yang terlihat di $subject, lalu terjemahkan ke bahasa Indonesia (bila sudah bahasa Indonesia, terjemahkan ke bahasa Inggris). Tulis teks aslinya lalu terjemahannya"
    QuickAction.EXPLAIN_STEPS ->
        "Jelaskan langkah demi langkah cara menyelesaikan $subject, bukan cuma jawaban akhirnya. Tulis caranya baru jawabannya"
    QuickAction.COMPARE_PHOTOS -> "Bandingkan $subject, sebutkan persamaan dan perbedaannya secara rinci"
}

private val subjects = listOf("teks berikut", "isi dokumen ini", "teks di foto ini", "foto ini", "foto-foto ini")

/** Every instruction a chip can write, so tapping another chip replaces it instead of stacking up. */
private val allInstructions: List<String> =
    QuickAction.entries.flatMap { action -> subjects.map { instruction(action, it) } }
        .sortedByDescending { it.length }

/**
 * The message box after tapping [action]. Text already typed becomes what the instruction is about;
 * with an empty box it is about the attached document or photo.
 */
fun applyQuickAction(action: QuickAction, draft: String, hasDocument: Boolean, hasPhotos: Boolean): String {
    val own = stripInstruction(draft).trim()
    if (own.isNotEmpty()) return instruction(action, "teks berikut") + ":\n\n" + own
    val subject = when {
        action == QuickAction.COMPARE_PHOTOS -> "foto-foto ini"
        action == QuickAction.DESCRIBE_PHOTO -> "foto ini"
        action == QuickAction.EXPLAIN_STEPS && hasPhotos -> "foto ini"
        hasPhotos -> "teks di foto ini"
        hasDocument -> "isi dokumen ini"
        else -> return instruction(action, "teks berikut") + ":\n\n"
    }
    return instruction(action, subject) + "."
}

/** Removes an instruction a chip wrote earlier, keeping what the user typed. */
fun stripInstruction(draft: String): String {
    val found = allInstructions.firstOrNull { draft.startsWith(it) } ?: return draft
    return draft.removePrefix(found).removePrefix(".").removePrefix(":").trimStart('\n', ' ')
}
